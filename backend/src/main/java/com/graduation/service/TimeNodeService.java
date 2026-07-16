package com.graduation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.graduation.entity.TimeNode;

import java.util.List;

public interface TimeNodeService extends IService<TimeNode> {
    TimeNode getByCode(String code);

    /**
     * 根据编码和年级查询时间节点
     */
    TimeNode getByCodeAndGrade(String code, String grade);

    /**
     * 检查指定节点是否对当前年级激活（status=1 且 年级匹配）
     */
    boolean isActive(String code, String grade);

    /**
     * 检查指定节点是否对当前年级开放（status=1 且 年级匹配 且 时间在范围内）
     */
    boolean isNodeOpen(String nodeCode, String grade);

    /**
     * 检查指定节点是否已激活（status=1）
     */
    boolean isNodeActive(String nodeCode);

    /**
     * 获取某年级某个阶段的所有时间节点
     */
    List<TimeNode> getPhaseNodes(String phase, String grade);
}
