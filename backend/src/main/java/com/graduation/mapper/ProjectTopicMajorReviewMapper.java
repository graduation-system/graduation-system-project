package com.graduation.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.graduation.entity.ProjectTopicMajorReview;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
@Mapper public interface ProjectTopicMajorReviewMapper extends BaseMapper<ProjectTopicMajorReview> {
 List<ProjectTopicMajorReview> selectByTopicId(@Param("topicId") Long topicId);
 List<ProjectTopicMajorReview> selectByTopicIds(@Param("topicIds") List<Long> topicIds);

 /** 判断课题在「学生所属逻辑专业」下是否已有通过的专业审核明细。 */
 int countApprovedForStudentMajor(@Param("topicId") Long topicId, @Param("studentOrgId") Long studentOrgId);
}
