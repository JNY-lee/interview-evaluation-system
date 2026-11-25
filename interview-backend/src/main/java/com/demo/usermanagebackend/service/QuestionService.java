package com.demo.usermanagebackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.usermanagebackend.common.PageResult;
import com.demo.usermanagebackend.dto.QuestionVO;
import com.demo.usermanagebackend.mapper.QuestionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class QuestionService {

    @Autowired
    private QuestionMapper questionMapper;

    /**
     * 题库分页查询，directionId / difficulty / keyword 均可为 null
     */
    public PageResult<QuestionVO> page(Long directionId, Integer difficulty, String keyword,
                                       long pageNum, long pageSize) {
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        Page<QuestionVO> page = new Page<>(pageNum, pageSize);
        return PageResult.of(questionMapper.selectPageVO(page, directionId, difficulty, kw));
    }
}
