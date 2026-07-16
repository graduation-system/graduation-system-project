package com.graduation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.dto.DoubleInnovationApplyDTO;
import com.graduation.entity.DoubleInnovationApplication;
import com.graduation.entity.SysUser;

import java.util.List;

public interface DoubleInnovationService extends IService<DoubleInnovationApplication> {
    void apply(DoubleInnovationApplyDTO dto, SysUser student);
    void review(Long id, Integer status, String reason, Long reviewerId);
    List<DoubleInnovationApplication> listByStatus(Integer status);
    DoubleInnovationApplication getPendingByStudentId(Long studentId);
}
