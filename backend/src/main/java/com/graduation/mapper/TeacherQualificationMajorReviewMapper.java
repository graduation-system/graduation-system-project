package com.graduation.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.graduation.entity.TeacherQualificationMajorReview;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
@Mapper public interface TeacherQualificationMajorReviewMapper extends BaseMapper<TeacherQualificationMajorReview> {
 List<TeacherQualificationMajorReview> selectByQualificationId(@Param("qualificationId") Long qualificationId);
}
