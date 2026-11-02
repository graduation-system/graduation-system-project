package com.graduation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.graduation.entity.MentorAssignment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface MentorAssignmentMapper extends BaseMapper<MentorAssignment> {
    List<MentorAssignment> selectByTeacherId(@Param("teacherId") Long teacherId);
    List<MentorAssignment> selectByStudentId(@Param("studentId") Long studentId);
    List<MentorAssignment> selectByStudentIdForUpdate(@Param("studentId") Long studentId);
    List<MentorAssignment> selectByTopicIdForUpdate(@Param("topicId") Long topicId);
    int countByTeacherId(@Param("teacherId") Long teacherId);

    long countAssignmentPage(@Param("grade") String grade,
                              @Param("phase") String phase, @Param("status") Integer status, @Param("studentName") String studentName,
                              @Param("studentNo") String studentNo,
                              @Param("teacherName") String teacherName,
                              @Param("startTime") String startTime, @Param("endTime") String endTime,
                              @Param("className") String className, @Param("topicName") String topicName, @Param("targetMajorName") String targetMajorName,
                              @Param("studentId") Long studentId, @Param("departmentId") Long departmentId,
                              @Param("collegeAdmin") boolean collegeAdmin);

    List<Map<String, Object>> selectAssignmentPage(@Param("grade") String grade,
                              @Param("phase") String phase, @Param("status") Integer status, @Param("studentName") String studentName,
                              @Param("studentNo") String studentNo,
                              @Param("teacherName") String teacherName,
                              @Param("startTime") String startTime, @Param("endTime") String endTime,
                              @Param("sortField") String sortField, @Param("sortOrder") String sortOrder,
                              @Param("className") String className, @Param("topicName") String topicName, @Param("targetMajorName") String targetMajorName,
                              @Param("studentId") Long studentId, @Param("departmentId") Long departmentId,
                              @Param("collegeAdmin") boolean collegeAdmin,
                              @Param("offset") long offset, @Param("size") int size);
}
