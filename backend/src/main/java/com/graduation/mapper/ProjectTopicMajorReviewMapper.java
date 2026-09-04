package com.graduation.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.graduation.entity.ProjectTopicMajorReview;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;
@Mapper public interface ProjectTopicMajorReviewMapper extends BaseMapper<ProjectTopicMajorReview> {
 List<ProjectTopicMajorReview> selectByTopicId(@Param("topicId") Long topicId);
 List<ProjectTopicMajorReview> selectByTopicIds(@Param("topicIds") List<Long> topicIds);
}
