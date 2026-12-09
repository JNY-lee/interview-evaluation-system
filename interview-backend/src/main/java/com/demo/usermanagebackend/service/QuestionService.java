package com.demo.usermanagebackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.usermanagebackend.common.PageResult;
import com.demo.usermanagebackend.common.QuestionType;
import com.demo.usermanagebackend.common.QuestionValidator;
import com.demo.usermanagebackend.dto.QuestionVO;
import com.demo.usermanagebackend.mapper.QuestionMapper;
import com.demo.usermanagebackend.model.Question;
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

    /**
     * 题目详情（含参考答案与评分要点），供编辑弹窗回填
     */
    public Question detail(Long id) {
        return questionMapper.selectById(id);
    }

    /**
     * 新增题目，返回插入后的对象（含自增 id）
     */
    public Question create(Question question) {
        normalize(question);
        questionMapper.insert(question);
        // 回读一次，把数据库默认值（created_at）带出来，返回给前端
        return questionMapper.selectById(question.getId());
    }

    /**
     * 修改题目，返回更新后的对象
     */
    public Question update(Long id, Question question) {
        normalize(question);
        question.setId(id);
        questionMapper.updateById(question);
        return questionMapper.selectById(id);
    }

    /**
     * 删除题目
     */
    public boolean remove(Long id) {
        return questionMapper.deleteById(id) > 0;
    }

    private void normalize(Question question) {
        if (question.getDifficulty() == null || question.getDifficulty() < 1 || question.getDifficulty() > 3) {
            question.setDifficulty(2);
        }
        if (question.getCategory() == null || question.getCategory().isBlank()) {
            question.setCategory("综合");
        }
        if (question.getContent() != null) {
            question.setContent(question.getContent().trim());
        }

        String type = QuestionType.normalize(question.getQuestionType());
        question.setQuestionType(type);

        if (QuestionType.isObjective(type)) {
            if (QuestionType.TRUE_FALSE.equals(type)
                    && (question.getOptions() == null || question.getOptions().isBlank())) {
                question.setOptions("[\"A. 对\",\"B. 错\"]");
            }
            if (question.getOptions() != null) {
                question.setOptions(question.getOptions().trim());
            }
            question.setCorrectAnswer(QuestionValidator.normalizeAnswer(question.getCorrectAnswer()));
            if (question.getReferenceAnswer() == null) {
                question.setReferenceAnswer("");
            }
        } else {
            question.setOptions("");
            question.setCorrectAnswer("");
            if (question.getReferenceAnswer() == null) {
                question.setReferenceAnswer("");
            }
            if (question.getScorePoints() == null) {
                question.setScorePoints("");
            }
        }

        if (question.getReferenceAnswer() == null) {
            question.setReferenceAnswer("");
        }
        if (question.getScorePoints() == null) {
            question.setScorePoints("");
        }
    }
}
