package com.graduation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.graduation.entity.TeacherQualification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TeacherQualificationMapper extends BaseMapper<TeacherQualification> {
    List<TeacherQualification> selectByTeacherId(@Param("teacherId") Long teacherId);
    List<TeacherQualification> selectByMajorId(@Param("majorId") Long majorId);
}
