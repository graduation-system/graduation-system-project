package com.graduation.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.dto.DoubleInnovationApplyDTO;
import com.graduation.entity.DoubleInnovationApplication;
import com.graduation.entity.SysUser;

import java.util.List;

public interface DoubleInnovationService extends IService<DoubleInnovationApplication> {
    void apply(DoubleInnovationApplyDTO dto, SysUser student);
    void review(Long id, Integer status, String reason, Long reviewerId);
    IPage<DoubleInnovationApplication> pageApplications(long current, long size, Integer status);
    DoubleInnovationApplication getLatestByStudentId(Long studentId);
}
