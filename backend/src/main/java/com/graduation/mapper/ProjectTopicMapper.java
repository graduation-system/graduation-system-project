package com.graduation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.graduation.entity.ProjectTopic;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProjectTopicMapper extends BaseMapper<ProjectTopic> {
    List<ProjectTopic> selectByTeacherId(@Param("teacherId") Long teacherId);
    List<ProjectTopic> selectApprovedByTeacherId(@Param("teacherId") Long teacherId);
    int countByTeacherId(@Param("teacherId") Long teacherId);
    ProjectTopic selectByIdForUpdate(@Param("id") Long id);
    List<ProjectTopic> selectByIdsForUpdate(@Param("ids") List<Long> ids);
}

