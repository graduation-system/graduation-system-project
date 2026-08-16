package com.graduation.service.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.graduation.config.CacheHelper;
import com.graduation.dto.StudentUserImportDTO;
import com.graduation.dto.TeacherUserImportDTO;
import com.graduation.entity.Organization;
import com.graduation.entity.SysUser;
import com.graduation.mapper.OrganizationMapper;
import com.graduation.mapper.StudentSelectionMapper;
import com.graduation.mapper.SysUserMapper;
import com.graduation.service.SysUserService;
import com.graduation.vo.UserImportResultVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;


import java.io.IOException;
import java.io.Serializable;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    private final CacheHelper cacheHelper;
    private final RedisTemplate<String,String> redisTemplate;
    // Use BCryptPasswordEncoder directly to avoid circular dependency with SecurityConfig
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final OrganizationMapper organizationMapper;
    private final StudentSelectionMapper studentSelectionMapper;
    // Self-injection via Lazy to trigger @Transactional on batchInsertUsers
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private SysUserServiceImpl self;
    private final Map<String, UserImportResultVO> importResults = new ConcurrentHashMap<>();

    private static final String DEFAULT_PASSWORD = "admin123";
    private static final int BATCH_SIZE = 500;

    private static final String IMPORT_RESULT_KEY_PREFIX = "import:result:";
    private static final int IMPORT_RESULT_TTL_MINUTES = 60;

    @Override
    public SysUser getByUsername(String username) {
        String redisKey = usernameCacheKey(username);
        String cachedUserJson = null;

        // Redis 仅作为缓存：缓存服务器不可用时必须继续查询 MySQL，不能阻断登录。
        try {
            cachedUserJson = redisTemplate.opsForValue().get(redisKey);
            if (StrUtil.isNotBlank(cachedUserJson) && !"null".equals(cachedUserJson)) {
                return JSONObject.parseObject(cachedUserJson, SysUser.class);
            }
        } catch (RuntimeException e) {
            log.warn("[CACHE] Redis read failed for username={}, falling back to database: {}",
                    username, e.getMessage());
        }

        SysUser sysUser = baseMapper.selectByUsername(username);
        // 不缓存不存在的用户，避免用户后来创建或恢复后长期读到负缓存。
        try {
            if (sysUser != null) {
                redisTemplate.opsForValue().set(redisKey, JSONObject.toJSONString(sysUser), 15, TimeUnit.DAYS);
            } else if (cachedUserJson != null) {
                // 清理历史版本遗留的 "null" 负缓存。
                redisTemplate.delete(redisKey);
            }
        } catch (RuntimeException e) {
            log.warn("[CACHE] Redis write failed for username={}, database result will still be used: {}",
                    username, e.getMessage());
        }
        return sysUser;
    }

    @Override
    public SysUser getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || StrUtil.isBlank(auth.getName())) {
            return null;
        }
        return getByUsername(auth.getName());
    }

    @Override
    public boolean updateAdvisor(Long userId, Long advisorId) {
        SysUser user = getById(userId);
        Long oldAdvisorId = user != null ? user.getAdvisorId() : null;

        LambdaUpdateWrapper<SysUser> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(SysUser::getId, userId).set(SysUser::getAdvisorId, advisorId);
        boolean result = update(updateWrapper);

        if (!result) {
            return false;
        }

        // 修改导师会影响该学生的 myPhase 缓存（事务提交后执行）
        cacheHelper.evictAfterCommit("myPhase", "current_" + userId);
        cacheHelper.evictAfterCommit("myPhase", "can_" + userId);
        cacheHelper.bumpStudentDashboardVersionAfterCommit(userId);
        // 也影响 userList 缓存（因为列表可能包含导师信息）
        evictUserRoleCacheAfterCommit();
        // 清除旧导师和新导师的候选人缓存
        if (oldAdvisorId != null) {
            cacheHelper.evictAfterCommit("candidates", String.valueOf(oldAdvisorId));
        }
        if (advisorId != null) {
            cacheHelper.evictAfterCommit("candidates", String.valueOf(advisorId));
        }
        evictUsernameCacheAfterCommit(user != null ? user.getUsername() : null);
        return true;
    }

    @Override
    public boolean save(SysUser entity) {
        boolean result = super.save(entity);
        if (result) {
            evictUserRoleCacheAfterCommit();
            // 学生新增会影响按条件缓存的导师分配分页。
            cacheHelper.clearAfterCommit("assignmentStudentPage");
        }
        return result;
    }

    @Override
    public boolean updateById(SysUser entity) {
        SysUser existing = entity.getId() == null ? null : super.getById(entity.getId());
        String oldUsername = existing != null ? existing.getUsername() : null;
        boolean result = super.updateById(entity);
        // 用户信息变更，清除 userList 缓存（事务提交后执行）
        if (result) {
            evictUserRoleCacheAfterCommit();
            // 如果修改了 grade/advisorId/isDoubleInnovation，会影响学生阶段判断
            if (entity.getId() != null) {
                cacheHelper.evictAfterCommit("myPhase", "current_" + entity.getId());
                cacheHelper.evictAfterCommit("myPhase", "can_" + entity.getId());
                cacheHelper.bumpStudentDashboardVersionAfterCommit(entity.getId());
            }
            // 候选人列表关联 sys_user，班级、年级、双创标记等资料变化都会影响展示或阶段结果。
            if (entity.getId() != null) {
                evictCandidateCachesForStudentAfterCommit(entity.getId());
                bumpStudentDashboardsForAdvisorAfterCommit(entity.getId());
            }
            // 分配分页同样关联 sys_user（姓名、学号、年级、班级、状态），任意用户变更后统一失效。
            cacheHelper.clearAfterCommit("assignmentStudentPage");
            // 同时清除旧、新用户名键，覆盖改名和普通资料修改两种情况。
            SysUser loaded = super.getById(entity.getId());
            evictUsernameCacheAfterCommit(oldUsername);
            evictUsernameCacheAfterCommit(loaded != null ? loaded.getUsername() : null);
        }
        return result;
    }

    @Override
    public boolean removeById(Serializable id) {
        // 先查出用户信息用于清除缓存
        SysUser user = getById(id);
        boolean result = super.removeById(id);
        if (result) {
            evictUserRoleCacheAfterCommit();
            // 删除学生会影响分配分页；其候选人信息来自 sys_user 联表，也需要按关联教师失效。
            cacheHelper.clearAfterCommit("assignmentStudentPage");
            if (user != null && user.getId() != null) {
                evictCandidateCachesForStudentAfterCommit(user.getId());
                bumpStudentDashboardsForAdvisorAfterCommit(user.getId());
            }
            if (user != null && user.getUsername() != null) {
                // 删除后不能再通过 userId 回查用户，直接使用删除前的用户名。
                evictUsernameCacheAfterCommit(user.getUsername());
            }
        }
        return result;
    }

    @Override
    public boolean updateDoubleInnovationFlag(Long userId, Integer flag) {
        SysUser existing = getById(userId);
        LambdaUpdateWrapper<SysUser> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(SysUser::getId, userId).set(SysUser::getIsDoubleInnovation, flag);
        boolean result = update(updateWrapper);
        if (result) {
            evictUserRoleCacheAfterCommit();
            cacheHelper.evictAfterCommit("myPhase", "current_" + userId);
            cacheHelper.evictAfterCommit("myPhase", "can_" + userId);
            cacheHelper.bumpStudentDashboardVersionAfterCommit(userId);
            if (existing != null && !Objects.equals(existing.getIsDoubleInnovation(), flag)) {
                evictCandidateCachesForStudentAfterCommit(userId);
            }
            evictUsernameCacheAfterCommit(existing != null ? existing.getUsername() : null);
        }
        return result;
    }

    /**
     * 候选人列表关联学生资料（班级、年级、双创标记及阶段结果），
     * 只清理实际包含该学生志愿记录的教师缓存。
     */
    private void evictCandidateCachesForStudentAfterCommit(Long studentId) {
        studentSelectionMapper.selectByStudentId(studentId).stream()
                .map(SysUserServiceImpl::getTeacherId)
                .filter(Objects::nonNull)
                .distinct()
                .forEach(teacherId -> cacheHelper.evictAfterCommit("candidates", String.valueOf(teacherId)));
    }

    /**
     * 学生工作台会展示本科导师姓名；教师资料变更时仅刷新实际关联该教师的学生。
     */
    private void bumpStudentDashboardsForAdvisorAfterCommit(Long advisorId) {
        list(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getAdvisorId, advisorId)
                .like(SysUser::getRoleCodes, "STUDENT"))
                .forEach(student -> cacheHelper.bumpStudentDashboardVersionAfterCommit(student.getId()));
    }

    private static Long getTeacherId(com.graduation.entity.StudentSelection selection) {
        return selection.getTeacherId();
    }

    /**
     * 清除 userList 缓存中所有角色的缓存（按缓存键精确清除）
     */
    private void evictUserRoleCache() {
        cacheHelper.evict("userList", "role_TEACHER");
        cacheHelper.evict("userList", "role_STUDENT");
        cacheHelper.evict("userList", "role_all");
    }

    /**
     * 事务提交后清除 userList 缓存中所有角色的缓存
     */
    private void evictUserRoleCacheAfterCommit() {
        cacheHelper.evictAfterCommit("userList", "role_TEACHER");
        cacheHelper.evictAfterCommit("userList", "role_STUDENT");
        cacheHelper.evictAfterCommit("userList", "role_all");
    }

    /**
     * 查询教师/学生列表（带缓存）
     */
    @Cacheable(value = "userList", key = "'role_' + (#roleType != null ? #roleType : 'all')")
    public List<SysUser> listByRole(String roleType) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getStatus, 1);
        if ("TEACHER".equals(roleType)) {
            wrapper.and(w -> w.like(SysUser::getRoleCodes, "TEACHER"));
        } else if ("STUDENT".equals(roleType)) {
            wrapper.and(w -> w.like(SysUser::getRoleCodes, "STUDENT"));
        }
        wrapper.orderByAsc(SysUser::getId);
        return list(wrapper);
    }

    @Override
    public String startImportTask(MultipartFile file, String roleType) {
        if (!"STUDENT".equals(roleType) && !"TEACHER".equals(roleType)) {
            throw new IllegalArgumentException("仅支持导入学生或教师");
        }
        String taskId = UUID.randomUUID().toString();
        UserImportResultVO result = new UserImportResultVO();
        result.setTaskId(taskId);
        result.setStatus("PROCESSING");
        result.setTotalCount(0);
        result.setSuccessCount(0);
        result.setFailedCount(0);
        importResults.put(taskId, result);
        executeImportAsync(taskId, file, roleType);
        return taskId;
    }

    @Override
    public UserImportResultVO getImportResult(String taskId) {
        // 先查内存缓存
        UserImportResultVO result = importResults.get(taskId);
        if (result != null) {
            return result;
        }
        // 再查 Redis 缓存（服务重启后可恢复）
        String redisKey = IMPORT_RESULT_KEY_PREFIX + taskId;
        String json = redisTemplate.opsForValue().get(redisKey);
        if (json != null) {
            result = JSONObject.parseObject(json, UserImportResultVO.class);
            // 回填内存缓存
            importResults.put(taskId, result);
        }
        return result;
    }

    @Async("asyncExecutor")
    public void executeImportAsync(String taskId, MultipartFile file, String roleType) {
        UserImportResultVO result = importResults.get(taskId);
        List<UserImportResultVO.FailedRow> failedRows = new ArrayList<>();
        List<ImportRow> allData;

        try {
            allData = readImportRows(file, roleType);
        } catch (Exception e) {
            log.error("读取Excel文件失败", e);
            result.setStatus("FAILED");
            result.setTotalCount(0);
            result.setSuccessCount(0);
            result.setFailedCount(1);
            UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
            row.setRowNumber(0);
            row.setReason("读取Excel文件失败: " + e.getMessage());
            failedRows.add(row);
            result.setFailedRows(failedRows);
            saveImportResultToRedis(taskId, result);
            return;
        }

        result.setTotalCount(allData.size());

        Map<String, List<Organization>> orgNameToOrgMap = buildOrgNameToOrgMap();
        Map<String, Long> teacherUsernameToIdMap = buildTeacherUsernameToIdMap();

        Set<String> existingUsernames = getExistingUsernames(allData.stream()
                .map(ImportRow::username)
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .collect(Collectors.toList()));

        Set<String> seenUsernames = new HashSet<>();
        List<SysUser> usersToInsert = new ArrayList<>();
        int skippedCount = 0; // 数据库已存在的数量（不算失败也不算成功）
        String encodedPassword = passwordEncoder.encode(DEFAULT_PASSWORD);

        for (int i = 0; i < allData.size(); i++) {
            ImportRow dto = allData.get(i);
            int rowNumber = i + 2;

            if (StrUtil.isBlank(dto.username())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("用户名为空");
                failedRows.add(row);
                continue;
            }

            if (StrUtil.isBlank(dto.realName())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("姓名为空");
                failedRows.add(row);
                continue;
            }

            if (StrUtil.isBlank(dto.orgName())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("所属机构为空");
                failedRows.add(row);
                continue;
            }

            if ("STUDENT".equals(roleType) && StrUtil.isBlank(dto.gender())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("性别为空");
                failedRows.add(row);
                continue;
            }

            if ("STUDENT".equals(roleType) && StrUtil.isBlank(dto.phone())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("手机号为空");
                failedRows.add(row);
                continue;
            }

            if ("STUDENT".equals(roleType) && StrUtil.isBlank(dto.grade())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("年级为空");
                failedRows.add(row);
                continue;
            }

            if ("STUDENT".equals(roleType) && StrUtil.isBlank(dto.className())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("班级为空");
                failedRows.add(row);
                continue;
            }

            if ("TEACHER".equals(roleType) && StrUtil.isBlank(dto.gender())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("性别为空");
                failedRows.add(row);
                continue;
            }

            if ("TEACHER".equals(roleType) && StrUtil.isBlank(dto.phone())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("手机号为空");
                failedRows.add(row);
                continue;
            }

            String username = dto.username().trim();

            // 检查 Excel 内部重复（只拒绝第二次及以后的重复行）
            if (!seenUsernames.add(username)) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("用户名在导入文件中重复");
                failedRows.add(row);
                continue;
            }

            // 数据库已存在 → 跳过（不算失败）
            if (existingUsernames.contains(username)) {
                skippedCount++;
                continue;
            }

            List<Organization> organizations = orgNameToOrgMap.get(dto.orgName().trim());
            if (organizations == null || organizations.isEmpty()) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("所属机构不存在或已禁用: " + dto.orgName());
                failedRows.add(row);
                continue;
            }

            List<Organization> matchedOrganizations = organizations.stream()
                    .filter(org -> "STUDENT".equals(roleType)
                            ? "MAJOR".equals(org.getOrgType()) && dto.className().trim().equals(org.getClassName())
                            : "DEPT".equals(org.getOrgType()) || "MAJOR".equals(org.getOrgType()))
                    .toList();
            if (matchedOrganizations.isEmpty()) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("STUDENT".equals(roleType)
                        ? "该专业下不存在该班级: " + dto.orgName() + " " + dto.className()
                        : "教师所属机构必须是系或专业: " + dto.orgName());
                failedRows.add(row);
                continue;
            }

            if (matchedOrganizations.size() > 1) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("STUDENT".equals(roleType)
                        ? "专业班级配置重复，请联系管理员处理: " + dto.orgName() + " " + dto.className()
                        : "所属机构名称重复，请联系管理员处理: " + dto.orgName());
                failedRows.add(row);
                continue;
            }
            Organization organization = matchedOrganizations.get(0);

            Long advisorId = null;
            if ("STUDENT".equals(roleType) && StrUtil.isNotBlank(dto.advisorUsername())) {
                advisorId = teacherUsernameToIdMap.get(dto.advisorUsername().trim());
                if (advisorId == null) {
                    UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                    row.setRowNumber(rowNumber);
                    row.setReason("导师工号不存在或教师已禁用: " + dto.advisorUsername());
                    failedRows.add(row);
                    continue;
                }
            }

            SysUser user = new SysUser();
            user.setUsername(username);
            user.setPassword(encodedPassword);
            user.setRealName(dto.realName().trim());
            user.setOrgId(organization.getId());
            user.setOrgType(organization.getOrgType());
            user.setRoleCodes(roleType);
            user.setGender(StrUtil.isBlank(dto.gender()) ? "男" : dto.gender().trim());
            user.setPhone(dto.phone());
            user.setEmail(dto.email());
            user.setGrade("STUDENT".equals(roleType) ? dto.grade() : null);
            user.setClassName("STUDENT".equals(roleType) ? dto.className() : null);
            user.setAdvisorId(advisorId);
            user.setStatus(1);
            user.setCreateTime(LocalDateTime.now());
            usersToInsert.add(user);
        }

        // 一次性批量插入，保证原子性（通过 self 代理调用以触发 @Transactional）
        int successCount = self.batchInsertUsers(usersToInsert);
        result.setSuccessCount(successCount);
        result.setSkippedCount(skippedCount);
        result.setFailedCount(failedRows.size());
        result.setFailedRows(failedRows);
        result.setStatus("COMPLETED");

        saveImportResultToRedis(taskId, result);
        evictUserRoleCacheAfterCommit();
        // 批量导入学生后，按学生表查询的分配分页需要整体失效。
        cacheHelper.clearAfterCommit("assignmentStudentPage");

        log.info("导入任务完成, taskId={}, total={}, success={}, skipped={}, failed={}",
                taskId, result.getTotalCount(), successCount, skippedCount, failedRows.size());
    }

    private List<ImportRow> readImportRows(MultipartFile file, String roleType) throws IOException {
        List<ImportRow> rows = new ArrayList<>();
        if ("STUDENT".equals(roleType)) {
            EasyExcel.read(file.getInputStream(), StudentUserImportDTO.class,
                    new AnalysisEventListener<StudentUserImportDTO>() {
                        @Override
                        public void invoke(StudentUserImportDTO data, AnalysisContext context) {
                            rows.add(new ImportRow(data.getUsername(), data.getRealName(), data.getGender(),
                                    data.getPhone(), data.getEmail(), data.getGrade(), data.getClassName(), data.getOrgName(),
                                    data.getAdvisorUsername()));
                        }

                        @Override
                        public void doAfterAllAnalysed(AnalysisContext context) {
                        }
                    }).sheet().doRead();
        } else {
            EasyExcel.read(file.getInputStream(), TeacherUserImportDTO.class,
                    new AnalysisEventListener<TeacherUserImportDTO>() {
                        @Override
                        public void invoke(TeacherUserImportDTO data, AnalysisContext context) {
                            rows.add(new ImportRow(data.getUsername(), data.getRealName(), data.getGender(),
                                    data.getPhone(), data.getEmail(), null, null, data.getOrgName(), null));
                        }

                        @Override
                        public void doAfterAllAnalysed(AnalysisContext context) {
                        }
                    }).sheet().doRead();
        }
        log.info("Excel解析完成, 共{}条数据", rows.size());
        return rows;
    }

    private Map<String, List<Organization>> buildOrgNameToOrgMap() {
        List<Organization> orgs = organizationMapper.selectList(null);
        Map<String, List<Organization>> map = new HashMap<>();
        for (Organization org : orgs) {
            if (org.getStatus() != null && org.getStatus() == 1 && StrUtil.isNotBlank(org.getName())) {
                map.computeIfAbsent(org.getName().trim(), key -> new ArrayList<>()).add(org);
            }
        }
        return map;
    }

    private Map<String, Long> buildTeacherUsernameToIdMap() {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getStatus, 1);
        wrapper.like(SysUser::getRoleCodes, "TEACHER");
        wrapper.select(SysUser::getId, SysUser::getUsername);
        List<SysUser> teachers = list(wrapper);
        Map<String, Long> map = new HashMap<>();
        for (SysUser teacher : teachers) {
            if (StrUtil.isNotBlank(teacher.getUsername())) {
                map.put(teacher.getUsername().trim(), teacher.getId());
            }
        }
        return map;
    }

    private Set<String> getExistingUsernames(List<String> usernames) {
        if (usernames == null || usernames.isEmpty()) {
            return Collections.emptySet();
        }
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(SysUser::getUsername, usernames);
        wrapper.select(SysUser::getUsername);
        List<SysUser> existing = list(wrapper);
        return existing.stream()
                .map(SysUser::getUsername)
                .collect(Collectors.toSet());
    }

    /**
     * 通过 self 代理调用，确保 @Transactional 生效
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchInsertUsers(List<SysUser> users) {
        if (users == null || users.isEmpty()) {
            return 0;
        }
        for (int i = 0; i < users.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, users.size());
            List<SysUser> batch = users.subList(i, end);
            saveBatch(batch, BATCH_SIZE);
        }
        return users.size();
    }

    private void saveImportResultToRedis(String taskId, UserImportResultVO result) {
        String redisKey = IMPORT_RESULT_KEY_PREFIX + taskId;
        redisTemplate.opsForValue().set(redisKey, JSONObject.toJSONString(result), IMPORT_RESULT_TTL_MINUTES, TimeUnit.MINUTES);
    }

    private String usernameCacheKey(String username) {
        return "username:" + username;
    }

    private void evictUsernameCacheAfterCommit(String username) {
        if (StrUtil.isBlank(username)) {
            return;
        }
        cacheHelper.afterCommit(() -> redisTemplate.delete(usernameCacheKey(username)));
    }

    @Override
    public void downloadTemplate(String roleType, HttpServletResponse response) throws IOException {
        if (!"STUDENT".equals(roleType) && !"TEACHER".equals(roleType)) {
            throw new IllegalArgumentException("仅支持下载学生或教师模板");
        }

        String fileName;
        if ("STUDENT".equals(roleType)) {
            fileName = "学生导入模板.xlsx";
        } else {
            fileName = "教师导入模板.xlsx";
        }

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename=" + encodedFileName);

        if ("STUDENT".equals(roleType)) {
            EasyExcel.write(response.getOutputStream(), StudentUserImportDTO.class)
                    .sheet("Sheet1").doWrite(Collections.emptyList());
        } else {
            EasyExcel.write(response.getOutputStream(), TeacherUserImportDTO.class)
                    .sheet("Sheet1").doWrite(Collections.emptyList());
        }
    }

    private record ImportRow(String username, String realName, String gender, String phone, String email,
                             String grade, String className, String orgName, String advisorUsername) {
    }

    @Override
    public void evictUserCache(Long userId) {
        if (userId == null) {
            return;
        }
        SysUser user = super.getById(userId);
        if (user != null && user.getUsername() != null) {
            evictUsernameCacheAfterCommit(user.getUsername());
            log.info("[CACHE] evictUserCache - deleted username:{} for userId={}", user.getUsername(), userId);
        } else {
            log.warn("[CACHE] evictUserCache - userId={} not found or username is null", userId);
        }
    }

    @Override
    public List<String> getClassNamesByOrgAndGrade(Long orgId, String grade) {
        if (orgId == null) return List.of();
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(SysUser::getClassName)
               .eq(SysUser::getOrgId, orgId)
               .eq(grade != null && !grade.isEmpty(), SysUser::getGrade, grade)
               .isNotNull(SysUser::getClassName)
               .ne(SysUser::getClassName, "")
               .orderByAsc(SysUser::getClassName);
        return this.list(wrapper).stream()
                .map(SysUser::getClassName)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
    }
}
