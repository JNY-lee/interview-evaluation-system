package com.demo.usermanagebackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.usermanagebackend.dto.QuestionVO;
import com.demo.usermanagebackend.model.Question;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface QuestionMapper extends BaseMapper<Question> {

    /**
     * 题库分页查询：联表带出方向名称，三个筛选条件都可空。
     * 列表只返回 id/directionId/directionName/category/difficulty/content，
     * 不返回参考答案与评分要点。
     */
    @Select("<script>" +
            "SELECT q.id, q.direction_id, d.name AS direction_name, q.category, q.difficulty, " +
            "q.question_type, q.content " +
            "FROM question q LEFT JOIN job_direction d ON q.direction_id = d.id " +
            "WHERE 1 = 1 " +
            "<if test='directionId != null'> AND q.direction_id = #{directionId} </if>" +
            "<if test='difficulty != null'> AND q.difficulty = #{difficulty} </if>" +
            "<if test='keyword != null and keyword != \"\"'> AND q.content LIKE CONCAT('%', #{keyword}, '%') </if>" +
            "ORDER BY q.id" +
            "</script>")
    IPage<QuestionVO> selectPageVO(Page<QuestionVO> page,
                                   @Param("directionId") Long directionId,
                                   @Param("difficulty") Integer difficulty,
                                   @Param("keyword") String keyword);
}
