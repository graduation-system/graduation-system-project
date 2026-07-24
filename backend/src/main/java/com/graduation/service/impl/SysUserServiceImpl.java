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

    private static final String DEFAULT_PASSWORD = "admin123";
    private static final int BATCH_SIZE = 500;

    private final Map<String, UserImportResultVO> importResults = new ConcurrentHashMap<>();

    @Override
    public SysUser getByUsername(String username) {
        if(redisTemplate.opsForValue().get("username:"+username)!=null){
            String sysUserJSON = redisTemplate.opsForValue().get("username:" + username);
            return JSONObject.parseObject(sysUserJSON, SysUser.class);
        }else{
            SysUser sysUser = baseMapper.selectByUsername(username);
            redisTemplate.opsForValue().set("username:"+username,JSONObject.toJSONString(sysUser),15, TimeUnit.DAYS);
            return sysUser;
        }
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
        return result;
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
        boolean result = super.updateById(entity);
        // 用户信息变更，清除 userList 缓存（事务提交后执行）
        if (result) {
            evictUserRoleCacheAfterCommit();
            // 如果修改了 grade/advisorId/isDoubleInnovation，会影响学生阶段判断
            if (entity.getId() != null) {
                cacheHelper.evictAfterCommit("myPhase", "current_" + entity.getId());
                cacheHelper.evictAfterCommit("myPhase", "can_" + entity.getId());
            }
        }
        return result;
    }

    @Override
    public boolean removeById(Serializable id) {
        boolean result = super.removeById(id);
        if (result) {
            evictUserRoleCacheAfterCommit();
        }
        return result;
    }

    @Override
    public boolean updateDoubleInnovationFlag(Long userId, Integer flag) {
        LambdaUpdateWrapper<SysUser> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(SysUser::getId, userId).set(SysUser::getIsDoubleInnovation, flag);
        boolean result = update(updateWrapper);
        if (result) {
            evictUserRoleCacheAfterCommit();
            cacheHelper.evictAfterCommit("myPhase", "current_" + userId);
            cacheHelper.evictAfterCommit("myPhase", "can_" + userId);
        }
        return result;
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
        return importResults.get(taskId);
    }

    @Async("asyncExecutor")
    public void executeImportAsync(String taskId, MultipartFile file, String roleType) {
        UserImportResultVO result = importResults.get(taskId);
        List<UserImportDTO> allData = new ArrayList<>();
        List<UserImportResultVO.FailedRow> failedRows = new ArrayList<>();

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
            return;
        }

        result.setTotalCount(allData.size());

        Map<String, Long> orgNameToId = buildOrgNameToIdMap();
        Map<String, Long> teacherNameToId = buildTeacherNameToIdMap();

        Set<String> existingUsernames = getExistingUsernames(allData.stream()
                .map(UserImportDTO::getUsername)
                .filter(Objects::nonNull)
                .collect(Collectors.toList()));

        Set<String> duplicateUsernames = findDuplicateUsernames(allData);

        List<SysUser> usersToInsert = new ArrayList<>();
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

            if (duplicateUsernames.contains(dto.getUsername())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("用户名重复");
                failedRows.add(row);
                continue;
            }

            if (existingUsernames.contains(dto.getUsername())) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("用户名已存在");
                failedRows.add(row);
                continue;
            }

            Long orgId = orgNameToId.get(dto.getOrgName().trim());
            if (orgId == null) {
                UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                row.setRowNumber(rowNumber);
                row.setReason("所属机构不存在: " + dto.getOrgName());
                failedRows.add(row);
                continue;
            }

            Long advisorId = null;
            if ("STUDENT".equals(roleType) && StrUtil.isNotBlank(dto.getAdvisorName())) {
                advisorId = teacherNameToId.get(dto.getAdvisorName().trim());
                if (advisorId == null) {
                    UserImportResultVO.FailedRow row = new UserImportResultVO.FailedRow();
                    row.setRowNumber(rowNumber);
                    row.setReason("导师不存在: " + dto.getAdvisorName());
                    failedRows.add(row);
                    continue;
                }
            }

            SysUser user = new SysUser();
            user.setUsername(dto.getUsername().trim());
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

        int successCount = batchInsertUsers(usersToInsert);
        result.setSuccessCount(successCount);
        result.setFailedCount(failedRows.size());
        result.setFailedRows(failedRows);
        result.setStatus("COMPLETED");

        evictUserRoleCacheAfterCommit();

        log.info("导入任务完成, taskId={}, total={}, success={}, failed={}",
                taskId, result.getTotalCount(), successCount, failedRows.size());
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
        Map<String, Long> map = new HashMap<>();
        for (SysUser teacher : teachers) {
            map.put(teacher.getRealName().trim(), teacher.getId());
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

    private Set<String> findDuplicateUsernames(List<UserImportDTO> dataList) {
        Set<String> seen = new HashSet<>();
        Set<String> duplicates = new HashSet<>();
        for (UserImportDTO dto : dataList) {
            if (StrUtil.isNotBlank(dto.getUsername())) {
                String username = dto.getUsername().trim();
                if (!seen.add(username)) {
                    duplicates.add(username);
                }
            }
        }
        return duplicates;
    }

    @Transactional(rollbackFor = Exception.class)
    public int batchInsertUsers(List<SysUser> users) {
        if (users == null || users.isEmpty()) {
            return 0;
        }
        int successCount = 0;
        for (int i = 0; i < users.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, users.size());
            List<SysUser> batch = users.subList(i, end);
            try {
                saveBatch(batch, BATCH_SIZE);
                successCount += batch.size();
                log.debug("批次插入成功, 起始索引={}, 数量={}", i, batch.size());
            } catch (Exception e) {
                log.error("批次插入失败, 起始索引={}, 数量={}, 错误={}", i, batch.size(), e.getMessage());
                break;
            }
        }
        return successCount;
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

            UserImportDTO example = new UserImportDTO();
            example.setUsername("2021001"); example.setRealName("张三"); example.setGender("男");
            example.setPhone("13800138000"); example.setEmail("zhangsan@example.com");
            example.setGrade("2021级"); example.setOrgName("计算机学院"); example.setAdvisorName("");

            data = Arrays.asList(header, example);
            fileName = "学生导入模板.xlsx";
        } else {
            UserImportDTO header = new UserImportDTO();
            header.setUsername("用户名"); header.setRealName("姓名"); header.setGender("性别");
            header.setPhone("手机号"); header.setEmail("邮箱"); header.setOrgName("所属机构");

            UserImportDTO example = new UserImportDTO();
            example.setUsername("T001"); example.setRealName("王老师"); example.setGender("男");
            example.setPhone("13900139000"); example.setEmail("wang@example.com");
            example.setOrgName("计算机学院");

            data = Arrays.asList(header, example);
            fileName = "教师导入模板.xlsx";
        }

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
        String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replaceAll("\\+", "%20");
        response.setHeader("Content-Disposition", "attachment;filename=" + encodedFileName);

        EasyExcel.write(response.getOutputStream(), UserImportDTO.class).sheet("Sheet1").doWrite(data);
    }
}
