package com.graduation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.graduation.entity.StudentSelection;
import com.graduation.vo.StudentSelectionVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StudentSelectionMapper extends BaseMapper<StudentSelection> {
    List<StudentSelection> selectByStudentId(@Param("studentId") Long studentId);
    List<StudentSelection> selectByStudentIdForUpdate(@Param("studentId") Long studentId);
    List<StudentSelection> selectByTopicId(@Param("topicId") Long topicId);
    List<StudentSelection> selectByTeacherId(@Param("teacherId") Long teacherId);
    List<StudentSelectionVO> selectByTeacherIdVO(@Param("teacherId") Long teacherId);
    int countByTopicId(@Param("topicId") Long topicId);
    int countSelectedStudentsByTopicId(@Param("topicId") Long topicId);
    List<Long> selectSelectedTopicIds(@Param("topicIds") List<Long> topicIds);
    int countByTeacherId(@Param("teacherId") Long teacherId);
    int countStudentAssigned(@Param("studentId") Long studentId);
    int countDistinctSelectedStudents(@Param("topicIds") List<Long> topicIds);
    int countDistinctSelectedStudentsByMajor(@Param("majorIds") List<Long> majorIds);
    int confirmStudent(@Param("id") Long studentSelectionId,@Param("teacherId") Long teacherId);
    int rejectOtherPendingByStudentId(@Param("studentId") Long studentId, @Param("keepId") Long keepId);
    int rejectOtherPendingByTopicId(@Param("topicId") Long topicId, @Param("keepId") Long keepId);
    List<StudentSelection> selectPendingByTopicId(@Param("topicId") Long topicId, @Param("keepId") Long keepId);
    
    Long countCandidatesByTeacherId(
            @Param("teacherId") Long teacherId,
            @Param("studentName") String studentName,
            @Param("studentNo") String studentNo,
            @Param("topicName") String topicName,
            @Param("isDoubleInnovation") Integer isDoubleInnovation,
            @Param("selectionPhase") String selectionPhase);
    
    List<StudentSelectionVO> selectCandidatesByTeacherIdPage(
            @Param("teacherId") Long teacherId,
            @Param("studentName") String studentName,
            @Param("studentNo") String studentNo,
            @Param("topicName") String topicName,
            @Param("isDoubleInnovation") Integer isDoubleInnovation,
            @Param("selectionPhase") String selectionPhase,
            @Param("offset") long offset,
            @Param("size") int size,
            @Param("sortBy") String sortBy,
            @Param("sortOrder") String sortOrder);
}

