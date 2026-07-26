package com.graduation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.entity.SysUser;
import com.graduation.vo.UserImportResultVO;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

public interface SysUserService extends IService<SysUser> {
    SysUser getByUsername(String username);
    SysUser getCurrentUser();
    boolean updateAdvisor(Long userId, Long advisorId);
    boolean updateDoubleInnovationFlag(Long userId, Integer flag);
    List<SysUser> listByRole(String roleType);

    String startImportTask(MultipartFile file, String roleType);

    UserImportResultVO getImportResult(String taskId);

    void downloadTemplate(String roleType, HttpServletResponse response) throws IOException;

    void evictUserCache(Long userId);

    List<String> getClassNamesByOrgAndGrade(Long orgId, String grade);
}
