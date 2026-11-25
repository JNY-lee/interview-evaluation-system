package com.demo.usermanagebackend.service;

import com.demo.usermanagebackend.common.BusinessException;
import com.demo.usermanagebackend.dto.AnswerRequest;
import com.demo.usermanagebackend.dto.AnswerVO;
import com.demo.usermanagebackend.dto.FinishVO;
import com.demo.usermanagebackend.dto.FollowUpVO;
import com.demo.usermanagebackend.dto.NextVO;
import com.demo.usermanagebackend.dto.QuestionBrief;
import com.demo.usermanagebackend.dto.StartRequest;
import com.demo.usermanagebackend.dto.StartVO;
import com.demo.usermanagebackend.mapper.InterviewAnswerMapper;
import com.demo.usermanagebackend.mapper.InterviewMapper;
import com.demo.usermanagebackend.model.InterviewAnswer;
import com.demo.usermanagebackend.model.InterviewSession;
import com.demo.usermanagebackend.model.Question;
import com.demo.usermanagebackend.model.QuestionFollowup;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 面试流程：开始 → 下一题 → 作答（含追问）→ 结束
 * 对应 docs/api.md 第 11~14 条
 */
@Service
public class InterviewService {

    @Autowired
    private InterviewMapper interviewMapper;

    @Autowired
    private InterviewAnswerMapper answerMapper;

    /**
     * 开始面试：按方向抽题（难度从低到高），创建会话，返回第一题
     */
    public StartVO start(Long userId, StartRequest request) {
        if (request.getDirectionId() == null) {
            throw BusinessException.badRequest("岗位方向不能为空");
        }
        Integer roundNo = request.getRoundNo() == null ? 1 : request.getRoundNo();

        List<Question> questions = interviewMapper.selectQuestionsByDirection(request.getDirectionId());
        if (questions.isEmpty()) {
            throw BusinessException.badRequest("该岗位方向暂无题目，请先维护题库");
        }

        InterviewSession session = new InterviewSession();
        session.setUserId(userId);
        session.setDirectionId(request.getDirectionId());
        session.setRoundNo(roundNo);
        session.setStatus(InterviewSession.STATUS_ONGOING);
        session.setStartTime(LocalDateTime.now());
        interviewMapper.insert(session);

        return new StartVO(session.getId(), questions.size(), brief(questions.get(0), 1));
    }

    /**
     * 下一题：currentSeq 是当前题号，返回第 currentSeq+1 题
     */
    public NextVO next(Long userId, Long sessionId, int currentSeq) {
        InterviewSession session = requireOngoingSession(userId, sessionId);
        List<Question> questions = interviewMapper.selectQuestionsByDirection(session.getDirectionId());

        // 题目下标 = currentSeq（0 基），等于当前题号就是下一题
        if (currentSeq < 0 || currentSeq >= questions.size()) {
            return new NextVO(null, true);
        }
        return new NextVO(brief(questions.get(currentSeq), currentSeq + 1), false);
    }

    /**
     * 提交作答：落库，命中追问关键词就返回追问，同时告诉前端下一题的 id
     */
    public AnswerVO answer(Long userId, Long sessionId, AnswerRequest request) {
        InterviewSession session = requireOngoingSession(userId, sessionId);

        if (request.getQuestionId() == null || request.getSequenceNo() == null) {
            throw BusinessException.badRequest("questionId 与 sequenceNo 不能为空");
        }
        String text = request.getAnswerText() == null ? "" : request.getAnswerText().trim();

        InterviewAnswer answer = new InterviewAnswer();
        answer.setSessionId(session.getId());
        answer.setQuestionId(request.getQuestionId());
        answer.setSequenceNo(request.getSequenceNo());
        answer.setAnswerText(text);
        answer.setAnswerTime(LocalDateTime.now());
        answerMapper.insert(answer);

        List<Question> questions = interviewMapper.selectQuestionsByDirection(session.getDirectionId());
        Long nextQuestionId = request.getSequenceNo() < questions.size()
                ? questions.get(request.getSequenceNo()).getId()
                : null;

        return new AnswerVO(true, matchFollowUp(request.getQuestionId(), text), nextQuestionId);
    }

    /**
     * 结束面试：状态置为已结束，end_time 落库。
     * 评分与报告在下一步实现（届时改为 status=3 并写 evaluation）
     */
    public FinishVO finish(Long userId, Long sessionId) {
        InterviewSession session = requireOngoingSession(userId, sessionId);

        session.setStatus(InterviewSession.STATUS_FINISHED);
        session.setEndTime(LocalDateTime.now());
        interviewMapper.updateById(session);

        return new FinishVO(session.getId(), session.getStatus(), session.getTotalScore(), null);
    }

    /**
     * 会话校验：必须存在、必须是本人的、必须还在进行中
     */
    private InterviewSession requireOngoingSession(Long userId, Long sessionId) {
        InterviewSession session = interviewMapper.selectById(sessionId);
        if (session == null) {
            throw BusinessException.notFound("会话不存在");
        }
        if (!session.getUserId().equals(userId)) {
            throw BusinessException.forbidden("无权访问该会话");
        }
        if (!Integer.valueOf(InterviewSession.STATUS_ONGOING).equals(session.getStatus())) {
            throw BusinessException.badRequest("会话已结束");
        }
        return session;
    }

    /**
     * 追问匹配：答案里包含 trigger_keyword 就返回对应追问，取第一条命中的
     */
    private FollowUpVO matchFollowUp(Long questionId, String answerText) {
        if (answerText.isEmpty()) {
            return null;
        }
        List<QuestionFollowup> followups = interviewMapper.selectFollowups(questionId);
        for (QuestionFollowup followup : followups) {
            String keyword = followup.getTriggerKeyword();
            if (keyword != null && !keyword.isBlank() && answerText.contains(keyword)) {
                return new FollowUpVO(followup.getFollowupContent());
            }
        }
        return null;
    }

    private QuestionBrief brief(Question question, int sequenceNo) {
        return new QuestionBrief(question.getId(), sequenceNo, question.getContent(), question.getDifficulty());
    }
}
