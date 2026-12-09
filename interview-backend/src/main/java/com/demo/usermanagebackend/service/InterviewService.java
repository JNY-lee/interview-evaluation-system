package com.demo.usermanagebackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.usermanagebackend.common.BusinessException;
import com.demo.usermanagebackend.common.PageResult;
import com.demo.usermanagebackend.common.QuestionType;
import com.demo.usermanagebackend.common.QuestionValidator;
import com.demo.usermanagebackend.dto.AnswerRequest;
import com.demo.usermanagebackend.dto.AnswerVO;
import com.demo.usermanagebackend.dto.FinishVO;
import com.demo.usermanagebackend.dto.FollowUpVO;
import com.demo.usermanagebackend.dto.HistoryVO;
import com.demo.usermanagebackend.dto.NextVO;
import com.demo.usermanagebackend.dto.QuestionBrief;
import com.demo.usermanagebackend.dto.StartRequest;
import com.demo.usermanagebackend.dto.StartVO;
import com.demo.usermanagebackend.mapper.DirectionMapper;
import com.demo.usermanagebackend.mapper.InterviewAnswerMapper;
import com.demo.usermanagebackend.mapper.InterviewMapper;
import com.demo.usermanagebackend.mapper.InterviewSessionQuestionMapper;
import com.demo.usermanagebackend.mapper.QuestionMapper;
import com.demo.usermanagebackend.model.Evaluation;
import com.demo.usermanagebackend.model.InterviewAnswer;
import com.demo.usermanagebackend.model.InterviewSession;
import com.demo.usermanagebackend.model.InterviewSessionQuestion;
import com.demo.usermanagebackend.model.JobDirection;
import com.demo.usermanagebackend.model.Question;
import com.demo.usermanagebackend.model.QuestionFollowup;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 面试流程：开始 → 下一题 → 作答（含追问）→ 结束。
 *
 * 自适应规则：
 * 1. 每答完一题，用 EvaluationService.questionQuality 算单题质量；
 * 2. 质量 >= 0.75 下一题升难度，<= 0.45 降难度，否则保持；
 * 3. 第 2 轮开始读取上一轮总分与五维分：总分低从简单题起，总分高从难题起；
 *    上一轮最弱维度是「语言表达/逻辑思维」优先简答题，是「专业知识/岗位匹配」优先客观题。
 */
@Service
public class InterviewService {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int MAX_QUESTIONS = 10;
    private static final String PREFER_OBJECTIVE = "OBJECTIVE";

    @Autowired
    private InterviewMapper interviewMapper;

    @Autowired
    private InterviewAnswerMapper answerMapper;

    @Autowired
    private DirectionMapper directionMapper;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private InterviewSessionQuestionMapper sessionQuestionMapper;

    @Autowired
    private EvaluationService evaluationService;

    /**
     * 开始面试：创建会话，按轮次策略选第一题并写入题目计划。
     */
    public StartVO start(Long userId, StartRequest request) {
        if (request.getDirectionId() == null) {
            throw BusinessException.badRequest("岗位方向不能为空");
        }
        Integer roundNo = request.getRoundNo() == null ? 1 : request.getRoundNo();
        if (roundNo < 1 || roundNo > 5) {
            throw BusinessException.badRequest("轮次只能是 1~5");
        }

        List<Question> pool = interviewMapper.selectQuestionsByDirection(request.getDirectionId());
        if (pool.isEmpty()) {
            throw BusinessException.badRequest("该岗位方向暂无题目，请先维护题库");
        }
        int desired = Math.min(MAX_QUESTIONS, pool.size());

        RoundStrategy strategy = buildRoundStrategy(userId, request.getDirectionId(), roundNo);
        Question first = chooseQuestion(pool, new HashSet<>(), strategy.targetDifficulty, strategy.preferredType);

        InterviewSession session = new InterviewSession();
        session.setUserId(userId);
        session.setDirectionId(request.getDirectionId());
        session.setRoundNo(roundNo);
        session.setStatus(InterviewSession.STATUS_ONGOING);
        session.setStartTime(LocalDateTime.now());
        interviewMapper.insert(session);

        savePlan(session.getId(), first, 1, strategy.targetDifficulty);
        return new StartVO(session.getId(), desired, brief(first, 1));
    }

    /**
     * 下一题：优先读本场题目计划；旧会话没有计划时退回固定题序。
     */
    public NextVO next(Long userId, Long sessionId, int currentSeq) {
        InterviewSession session = requireOngoingSession(userId, sessionId);
        List<Question> pool = interviewMapper.selectQuestionsByDirection(session.getDirectionId());
        int desired = Math.min(MAX_QUESTIONS, pool.size());
        if (currentSeq >= desired) {
            return new NextVO(null, true);
        }

        InterviewSessionQuestion planned = findPlan(sessionId, currentSeq + 1);
        if (planned != null) {
            Question question = questionMapper.selectById(planned.getQuestionId());
            if (question != null) {
                return new NextVO(brief(question, currentSeq + 1), false);
            }
        }

        // 兼容旧会话：旧数据没有题目计划，按原固定题序返回
        if (findPlan(sessionId, currentSeq) == null && findPlan(sessionId, currentSeq + 1) == null) {
            if (currentSeq < 0 || currentSeq >= pool.size()) {
                return new NextVO(null, true);
            }
            return new NextVO(brief(pool.get(currentSeq), currentSeq + 1), false);
        }

        Question next = chooseNextAfterAnswer(session, pool, currentSeq);
        if (next == null) {
            return new NextVO(null, true);
        }
        int target = findPlan(sessionId, currentSeq) == null
                ? difficulty(next)
                : nextTargetDifficulty(findPlan(sessionId, currentSeq), next);
        savePlan(sessionId, next, currentSeq + 1, target);
        return new NextVO(brief(next, currentSeq + 1), false);
    }

    /**
     * 提交作答：保存答案、匹配追问、并根据本题质量提前准备下一题。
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

        Question question = questionMapper.selectById(request.getQuestionId());
        if (question == null) {
            throw BusinessException.badRequest("题目不存在");
        }
        List<Question> pool = interviewMapper.selectQuestionsByDirection(session.getDirectionId());

        // 自适应：本题质量决定下一题目标难度
        double quality = evaluationService.questionQuality(question, text);
        InterviewSessionQuestion currentPlan = findPlan(sessionId, request.getSequenceNo());
        int currentTarget = currentPlan == null || currentPlan.getTargetDifficulty() == null
                ? difficulty(question) : currentPlan.getTargetDifficulty();
        int nextTarget = adjustTarget(currentTarget, quality);

        Set<Long> selected = selectedQuestionIds(sessionId);
        Question next = chooseQuestion(pool, selected, nextTarget, null);
        int sequenceNo = request.getSequenceNo() == null ? 0 : request.getSequenceNo();
        if (next != null && sequenceNo > 0 && sequenceNo < MAX_QUESTIONS) {
            savePlan(sessionId, next, sequenceNo + 1, nextTarget);
        }

        return new AnswerVO(true, matchFollowUp(question, text), next == null ? null : next.getId());
    }

    /**
     * 结束面试：先评分（写 evaluation + evaluation_item），再把会话置为「已评分」。
     */
    public FinishVO finish(Long userId, Long sessionId) {
        InterviewSession session = requireOngoingSession(userId, sessionId);

        session.setEndTime(LocalDateTime.now());
        Evaluation evaluation = evaluationService.evaluate(session);

        return new FinishVO(session.getId(), session.getStatus(), evaluation.getTotalScore(), evaluation.getId());
    }

    /**
     * 历史记录分页：学生只看自己；教师可传 userId 查指定学生，不传则看全部
     */
    public PageResult<HistoryVO> history(Long userId, Integer role, Long queryUserId,
                                          int pageNum, int pageSize) {
        boolean teacher = Integer.valueOf(1).equals(role);
        Long filterUserId = teacher ? queryUserId : userId;

        LambdaQueryWrapper<InterviewSession> wrapper = new LambdaQueryWrapper<InterviewSession>()
                .orderByDesc(InterviewSession::getStartTime)
                .orderByDesc(InterviewSession::getId);
        if (filterUserId != null) {
            wrapper.eq(InterviewSession::getUserId, filterUserId);
        }

        com.baomidou.mybatisplus.extension.plugins.pagination.Page<InterviewSession> page =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(
                        Math.max(pageNum, 1), Math.min(Math.max(pageSize, 1), 100));
        interviewMapper.selectPage(page, wrapper);

        Map<Long, String> directionNames = new HashMap<>();
        for (JobDirection direction : directionMapper.selectList(null)) {
            directionNames.put(direction.getId(), direction.getName());
        }

        List<HistoryVO> records = new ArrayList<>();
        for (InterviewSession session : page.getRecords()) {
            records.add(new HistoryVO(
                    session.getId(),
                    directionNames.get(session.getDirectionId()),
                    session.getRoundNo(),
                    session.getTotalScore(),
                    session.getStartTime() == null ? null : session.getStartTime().format(DATE_TIME),
                    session.getStatus()));
        }

        PageResult<HistoryVO> result = new PageResult<>();
        result.setRecords(records);
        result.setTotal(page.getTotal());
        result.setPageNum(page.getCurrent());
        result.setPageSize(page.getSize());
        return result;
    }

    // ------------------------------------------------------------------ 自适应策略

    private RoundStrategy buildRoundStrategy(Long userId, Long directionId, Integer roundNo) {
        RoundStrategy strategy = new RoundStrategy(1, null);
        if (roundNo == null || roundNo <= 1) {
            return strategy;
        }

        InterviewSession previous = interviewMapper.selectLatestEvaluatedSession(
                userId, directionId, roundNo - 1);
        if (previous == null || previous.getTotalScore() == null) {
            return strategy;
        }

        double total = previous.getTotalScore().doubleValue();
        if (total < 60) {
            strategy.targetDifficulty = 1;
        } else if (total < 80) {
            strategy.targetDifficulty = 2;
        } else {
            strategy.targetDifficulty = 3;
        }

        Map<String, BigDecimal> dimensions = evaluationService.dimensionScores(previous.getId());
        String weakDimension = null;
        BigDecimal weakScore = null;
        for (Map.Entry<String, BigDecimal> entry : dimensions.entrySet()) {
            if (entry.getValue() == null) {
                continue;
            }
            if (weakScore == null || entry.getValue().compareTo(weakScore) < 0) {
                weakScore = entry.getValue();
                weakDimension = entry.getKey();
            }
        }

        if ("专业知识".equals(weakDimension) || "岗位匹配".equals(weakDimension)) {
            strategy.preferredType = PREFER_OBJECTIVE;
        } else if ("语言表达".equals(weakDimension) || "逻辑思维".equals(weakDimension)) {
            strategy.preferredType = QuestionType.SHORT_ANSWER;
            strategy.targetDifficulty = Math.min(strategy.targetDifficulty, 2);
        } else if ("应变能力".equals(weakDimension)) {
            strategy.targetDifficulty = Math.max(strategy.targetDifficulty, 2);
        }
        return strategy;
    }

    private Question chooseNextAfterAnswer(InterviewSession session, List<Question> pool, int currentSeq) {
        InterviewAnswer lastAnswer = answerMapper.selectOne(new LambdaQueryWrapper<InterviewAnswer>()
                .eq(InterviewAnswer::getSessionId, session.getId())
                .eq(InterviewAnswer::getSequenceNo, currentSeq)
                .last("LIMIT 1"));
        Question lastQuestion = lastAnswer == null ? null : questionMapper.selectById(lastAnswer.getQuestionId());
        InterviewSessionQuestion currentPlan = findPlan(session.getId(), currentSeq);
        int currentTarget = currentPlan == null || currentPlan.getTargetDifficulty() == null
                ? difficulty(lastQuestion) : currentPlan.getTargetDifficulty();
        int target = currentTarget;
        if (lastAnswer != null) {
            target = adjustTarget(currentTarget,
                    evaluationService.questionQuality(lastQuestion, lastAnswer.getAnswerText()));
        }
        Set<Long> selected = selectedQuestionIds(session.getId());
        return chooseQuestion(pool, selected, target, null);
    }

    private Question chooseQuestion(List<Question> pool, Set<Long> selected, int targetDifficulty,
                                    String preferredType) {
        List<Question> candidates = new ArrayList<>();
        for (Question question : pool) {
            if (!selected.contains(question.getId())) {
                candidates.add(question);
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }

        List<Question> preferred = new ArrayList<>();
        if (preferredType != null) {
            for (Question question : candidates) {
                String type = QuestionType.normalize(question.getQuestionType());
                boolean match = PREFER_OBJECTIVE.equals(preferredType)
                        ? QuestionType.isObjective(type)
                        : preferredType.equals(type);
                if (match) {
                    preferred.add(question);
                }
            }
        }
        if (!preferred.isEmpty()) {
            candidates = preferred;
        }

        candidates.sort(Comparator
                .comparingInt((Question q) -> Math.abs(difficulty(q) - targetDifficulty))
                .thenComparingInt(q -> questionTypePenalty(q, preferredType))
                .thenComparingLong(Question::getId));
        return candidates.get(0);
    }

    private int questionTypePenalty(Question question, String preferredType) {
        if (preferredType == null) {
            return 0;
        }
        String type = QuestionType.normalize(question.getQuestionType());
        if (PREFER_OBJECTIVE.equals(preferredType)) {
            return QuestionType.isObjective(type) ? 0 : 1;
        }
        return preferredType.equals(type) ? 0 : 1;
    }

    private int adjustTarget(int currentTarget, double quality) {
        if (quality >= 0.75) {
            return Math.min(3, currentTarget + 1);
        }
        if (quality <= 0.45) {
            return Math.max(1, currentTarget - 1);
        }
        return currentTarget;
    }

    private int difficulty(Question question) {
        return question == null || question.getDifficulty() == null ? 2 : question.getDifficulty();
    }

    private int nextTargetDifficulty(InterviewSessionQuestion currentPlan, Question next) {
        return currentPlan.getTargetDifficulty() == null ? difficulty(next) : currentPlan.getTargetDifficulty();
    }

    // ------------------------------------------------------------------ 题目计划

    private InterviewSessionQuestion findPlan(Long sessionId, int sequenceNo) {
        return sessionQuestionMapper.selectOne(new LambdaQueryWrapper<InterviewSessionQuestion>()
                .eq(InterviewSessionQuestion::getSessionId, sessionId)
                .eq(InterviewSessionQuestion::getSequenceNo, sequenceNo)
                .last("LIMIT 1"));
    }

    private Set<Long> selectedQuestionIds(Long sessionId) {
        Set<Long> ids = new HashSet<>();
        List<InterviewSessionQuestion> plans = sessionQuestionMapper.selectList(
                new LambdaQueryWrapper<InterviewSessionQuestion>()
                        .eq(InterviewSessionQuestion::getSessionId, sessionId));
        for (InterviewSessionQuestion plan : plans) {
            ids.add(plan.getQuestionId());
        }
        return ids;
    }

    private void savePlan(Long sessionId, Question question, int sequenceNo, int targetDifficulty) {
        if (question == null || findPlan(sessionId, sequenceNo) != null) {
            return;
        }
        InterviewSessionQuestion plan = new InterviewSessionQuestion();
        plan.setSessionId(sessionId);
        plan.setQuestionId(question.getId());
        plan.setSequenceNo(sequenceNo);
        plan.setTargetDifficulty(targetDifficulty);
        sessionQuestionMapper.insert(plan);
    }

    // ------------------------------------------------------------------ 原有工具方法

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
     * 追问匹配：只有简答题才根据答案关键词触发，避免选择题答案误触发。
     */
    private FollowUpVO matchFollowUp(Question question, String answerText) {
        if (question == null || answerText == null || answerText.isEmpty()) {
            return null;
        }
        String type = QuestionType.normalize(question.getQuestionType());
        if (!QuestionType.SHORT_ANSWER.equals(type)) {
            return null;
        }
        List<QuestionFollowup> followups = interviewMapper.selectFollowups(question.getId());
        for (QuestionFollowup followup : followups) {
            String keyword = followup.getTriggerKeyword();
            if (keyword != null && !keyword.isBlank() && answerText.contains(keyword)) {
                return new FollowUpVO(followup.getFollowupContent());
            }
        }
        return null;
    }

    private QuestionBrief brief(Question question, int sequenceNo) {
        return new QuestionBrief(question.getId(), sequenceNo, question.getContent(),
                question.getDifficulty(), QuestionType.normalize(question.getQuestionType()),
                QuestionValidator.parseOptions(question.getOptions()));
    }

    private static class RoundStrategy {
        private int targetDifficulty;
        private String preferredType;

        private RoundStrategy(int targetDifficulty, String preferredType) {
            this.targetDifficulty = targetDifficulty;
            this.preferredType = preferredType;
        }
    }
}
