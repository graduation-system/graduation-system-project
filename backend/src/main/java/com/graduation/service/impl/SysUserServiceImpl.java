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
import com.graduation.dto.UserImportDTO;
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
        String sysUserJSON = redisTemplate.opsForValue().get(redisKey);
        if (sysUserJSON != null && !"null".equals(sysUserJSON)) {
            return JSONObject.parseObject(sysUserJSON, SysUser.class);
        }

        SysUser sysUser = baseMapper.selectByUsername(username);
        // 不缓存不存在的用户，避免用户后来创建或恢复后长期读到负缓存。
        if (sysUser != null) {
            redisTemplate.opsForValue().set(redisKey, JSONObject.toJSONString(sysUser), 15, TimeUnit.DAYS);
        } else if (sysUserJSON != null) {
            // 清理历史版本遗留的 "null" 负缓存。
            redisTemplate.delete(redisKey);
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
            }
            if (existing != null && entity.getIsDoubleInnovation() != null
                    && !Objects.equals(existing.getIsDoubleInnovation(), entity.getIsDoubleInnovation())) {
                evictCandidateCachesForStudentAfterCommit(entity.getId());
            }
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
            if (existing != null && !Objects.equals(existing.getIsDoubleInnovation(), flag)) {
                evictCandidateCachesForStudentAfterCommit(userId);
            }
            evictUsernameCacheAfterCommit(existing != null ? existing.getUsername() : null);
        }
        return result;
    }

    /**
     * 候选人排序和展示包含学生的双创标记，只清理实际包含该学生的教师缓存。
     */
    private void evictCandidateCachesForStudentAfterCommit(Long studentId) {
        studentSelectionMapper.selectByStudentId(studentId).stream()
                .map(SysUserServiceImpl::getTeacherId)
                .filter(Objects::nonNull)
                .distinct()
                .forEach(teacherId -> cacheHelper.evictAfterCommit("candidates", String.valueOf(teacherId)));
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
        List<UserImportDTO> allData = new ArrayList<>();

        try {
            EasyExcel.read(file.getInputStream(), UserImportDTO.class, new AnalysisEventListener<UserImportDTO>() {
                @Override
                public void invoke(UserImportDTO data, AnalysisContext context) {
                    allData.add(data);
                }

                @Override
                public void doAfterAllAnalysed(AnalysisContext context) {
                    log.info("Excel解析完成, 共{}条数据", allData.size());
                }
            }).sheet().doRead();
        } catch (IOException e) {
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
        } finally {
            try {
                file.getInputStream().close();
            } catch (IOException ignored) {}
        }

        result.setTotalCount(allData.size());

        Map<String, Long> orgNameToIdMap = buildOrgNameToIdMap();
        Map<String, Long> teacherNameToIdMap = buildTeacherNameToIdMap();

        Set<String> existingUsernames = getExistingUsernames(allData.stream()
                .map(UserImportDTO::getUsername)
                .filter(Objects::nonNull)
                .collect(Collectors.toList()));

        Set<String> seenUsernames = new HashSet<>();
        List<SysUser> usersToInsert = new ArrayList<>();
        int skippedCount = 0; // 数据库已存在的数量（不算失败也不算成功）
        String encodedPassword = passwordEncoder.encode(DEFAULT_PASSWORD);

        for (int i = 0; i < allData.size(); i++) {
            UserImportDTO dto = allData.get(i);
            int rowNumber = i + 2;

            if (StrUtil.isBlank(dto.getUsername())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("用户名为空");
                failedRows.add(row);
                continue;
            }

            if (StrUtil.isBlank(dto.getRealName())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("姓名为空");
                failedRows.add(row);
                continue;
            }

            if (StrUtil.isBlank(dto.getOrgName())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("所属机构为空");
                failedRows.add(row);
                continue;
            }

            String username = dto.getUsername().trim();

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

            Long orgId = orgNameToIdMap.get(dto.getOrgName().trim());
            if (orgId == null) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("所属机构不存在: " + dto.getOrgName());
                failedRows.add(row);
                continue;
            }

            Long advisorId = null;
            if ("STUDENT".equals(roleType) && StrUtil.isNotBlank(dto.getAdvisorName())) {
                advisorId = teacherNameToIdMap.get(dto.getAdvisorName().trim());
                if (advisorId == null) {
                    UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                    row.setRowNumber(rowNumber);
                    row.setReason("导师不存在: " + dto.getAdvisorName());
                    failedRows.add(row);
                    continue;
                }
            }

            SysUser user = new SysUser();
            user.setUsername(username);
            user.setPassword(encodedPassword);
            user.setRealName(dto.getRealName().trim());
            user.setOrgId(orgId);
            user.setRoleCodes(roleType);
            user.setGender(StrUtil.isBlank(dto.getGender()) ? "男" : dto.getGender().trim());
            user.setPhone(dto.getPhone());
            user.setEmail(dto.getEmail());
            user.setGrade(dto.getGrade());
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

        log.info("导入任务完成, taskId={}, total={}, success={}, skipped={}, failed={}",
                taskId, result.getTotalCount(), successCount, skippedCount, failedRows.size());
    }

    private Map<String, Long> buildOrgNameToIdMap() {
        List<Organization> orgs = organizationMapper.selectList(null);
        Map<String, Long> map = new HashMap<>();
        for (Organization org : orgs) {
            map.put(org.getName().trim(), org.getId());
        }
        return map;
    }

    private Map<String, Long> buildTeacherNameToIdMap() {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysUser::getStatus, 1);
        wrapper.like(SysUser::getRoleCodes, "TEACHER");
        List<SysUser> teachers = list(wrapper);
        // 使用姓名作为 key，同名时取第一条，避免后者覆盖前者
        Map<String, Long> map = new HashMap<>();
        for (SysUser teacher : teachers) {
            String name = teacher.getRealName().trim();
            if (!map.containsKey(name)) {
                map.put(name, teacher.getId());
            } else {
                log.warn("发现同名教师: \"{}\"，跳过后续同名记录。建议通过用户名区分。", name);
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
        List<UserImportDTO> data;
        String fileName;
        if ("STUDENT".equals(roleType)) {
            UserImportDTO header = new UserImportDTO();
            header.setUsername("用户名"); header.setRealName("姓名"); header.setGender("性别");
            header.setPhone("手机号"); header.setEmail("邮箱"); header.setGrade("年级");
            header.setOrgName("所属机构"); header.setAdvisorName("导师姓名");

            data = Collections.singletonList(header);
            fileName = "学生导入模板.xlsx";
        } else {
            UserImportDTO header = new UserImportDTO();
            header.setUsername("用户名"); header.setRealName("姓名"); header.setGender("性别");
            header.setPhone("手机号"); header.setEmail("邮箱"); header.setOrgName("所属机构");

            data = Collections.singletonList(header);
            fileName = "教师导入模板.xlsx";
        }

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename=" + encodedFileName);

        EasyExcel.write(response.getOutputStream(), UserImportDTO.class).sheet("Sheet1").doWrite(data);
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
}
