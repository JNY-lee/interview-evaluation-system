package com.demo.usermanagebackend.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 统计相关查询（趋势、班级统计）
 */
@Mapper
public interface StatsMapper {

    /**
     * 某个学生已完成且已评分（status=3）的会话，按开始时间升序
     */
    @Select("<script>" +
            "SELECT s.id AS sessionId, s.start_time AS startTime, e.total_score AS totalScore " +
            "FROM interview_session s JOIN evaluation e ON e.session_id = s.id " +
            "WHERE s.user_id = #{userId} AND s.status = 3 " +
            "<if test='directionId != null'> AND s.direction_id = #{directionId} </if>" +
            "ORDER BY s.start_time" +
            "</script>")
    List<Map<String, Object>> selectTrendSessions(@Param("userId") Long userId,
                                                  @Param("directionId") Long directionId);

    /**
     * 上述会话对应的五项维度得分
     */
    @Select("<script>" +
            "SELECT s.id AS sessionId, ei.dimension AS dimension, ei.score AS score " +
            "FROM interview_session s " +
            "JOIN evaluation e ON e.session_id = s.id " +
            "JOIN evaluation_item ei ON ei.evaluation_id = e.id " +
            "WHERE s.user_id = #{userId} AND s.status = 3 " +
            "<if test='directionId != null'> AND s.direction_id = #{directionId} </if>" +
            "</script>")
    List<Map<String, Object>> selectTrendDimensions(@Param("userId") Long userId,
                                                    @Param("directionId") Long directionId);

    /**
     * 班级学生人数（className 为空则统计全部学生）
     */
    @Select("<script>" +
            "SELECT COUNT(*) FROM sys_user WHERE role = 2 AND status = 1 " +
            "<if test='className != null and className != \"\"'> AND class_name = #{className} </if>" +
            "</script>")
    int countStudents(@Param("className") String className);

    /**
     * 已评分会话的总分列表（可按班级、方向过滤）
     */
    @Select("<script>" +
            "SELECT e.total_score AS totalScore " +
            "FROM interview_session s " +
            "JOIN evaluation e ON e.session_id = s.id " +
            "JOIN sys_user u ON u.id = s.user_id " +
            "WHERE s.status = 3 AND u.status = 1 " +
            "<if test='className != null and className != \"\"'> AND u.class_name = #{className} </if>" +
            "<if test='directionId != null'> AND s.direction_id = #{directionId} </if>" +
            "ORDER BY s.start_time" +
            "</script>")
    List<Map<String, Object>> selectClassScores(@Param("className") String className,
                                                @Param("directionId") Long directionId);

    /**
     * 班级各维度平均分
     */
    @Select("<script>" +
            "SELECT ei.dimension AS dimension, AVG(ei.score) AS avgScore " +
            "FROM interview_session s " +
            "JOIN evaluation e ON e.session_id = s.id " +
            "JOIN evaluation_item ei ON ei.evaluation_id = e.id " +
            "JOIN sys_user u ON u.id = s.user_id " +
            "WHERE s.status = 3 AND u.status = 1 " +
            "<if test='className != null and className != \"\"'> AND u.class_name = #{className} </if>" +
            "<if test='directionId != null'> AND s.direction_id = #{directionId} </if>" +
            "GROUP BY ei.dimension" +
            "</script>")
    List<Map<String, Object>> selectClassDimensionAvg(@Param("className") String className,
                                                      @Param("directionId") Long directionId);
}
