package com.demo.usermanagebackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.demo.usermanagebackend.dto.DirectionVO;
import com.demo.usermanagebackend.model.JobDirection;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DirectionMapper extends BaseMapper<JobDirection> {

    /**
     * 岗位方向列表，附带该方向下的题目数量（前端卡片上要显示"共 N 题"）
     */
    @Select("SELECT d.id, d.name, d.description, d.round_count, " +
            " (SELECT COUNT(*) FROM question q WHERE q.direction_id = d.id) AS question_count " +
            "FROM job_direction d ORDER BY d.id")
    List<DirectionVO> selectDirectionList();
}
