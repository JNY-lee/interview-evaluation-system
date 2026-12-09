package com.demo.usermanagebackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.demo.usermanagebackend.model.InterviewSession;
import com.demo.usermanagebackend.model.Question;
import com.demo.usermanagebackend.model.QuestionFollowup;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 面试会话相关查询
 */
@Mapper
public interface InterviewMapper extends BaseMapper<InterviewSession> {

    /**
     * 某方向的题目，按难度从低到高、同难度按 id 升序。
     * 顺序必须稳定，next 才能靠 currentSeq 定位下一题。
     */
    @Select("SELECT * FROM question WHERE direction_id = #{directionId} " +
            "ORDER BY difficulty ASC, id ASC")
    List<Question> selectQuestionsByDirection(@Param("directionId") Long directionId);

    /**
     * 某道题的全部追问规则
     */
    @Select("SELECT * FROM question_followup WHERE question_id = #{questionId}")
    List<QuestionFollowup> selectFollowups(@Param("questionId") Long questionId);

    /**
     * 找同一学生、同一方向、上一轮且已评分的最新会话，用于下一轮个性化出题。
     */
    @Select("SELECT * FROM interview_session " +
            "WHERE user_id = #{userId} AND direction_id = #{directionId} " +
            "AND round_no = #{roundNo} AND status = 3 " +
            "ORDER BY start_time DESC, id DESC LIMIT 1")
    InterviewSession selectLatestEvaluatedSession(@Param("userId") Long userId,
                                                  @Param("directionId") Long directionId,
                                                  @Param("roundNo") Integer roundNo);
}
