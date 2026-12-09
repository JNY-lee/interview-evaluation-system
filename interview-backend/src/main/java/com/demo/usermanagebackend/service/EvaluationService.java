package com.demo.usermanagebackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.demo.usermanagebackend.common.BusinessException;
import com.demo.usermanagebackend.common.QuestionType;
import com.demo.usermanagebackend.common.QuestionValidator;
import com.demo.usermanagebackend.dto.KeyIssueVO;
import com.demo.usermanagebackend.dto.ReportItemVO;
import com.demo.usermanagebackend.dto.ReportVO;
import com.demo.usermanagebackend.mapper.EvaluationItemMapper;
import com.demo.usermanagebackend.mapper.EvaluationMapper;
import com.demo.usermanagebackend.mapper.InterviewAnswerMapper;
import com.demo.usermanagebackend.mapper.InterviewMapper;
import com.demo.usermanagebackend.mapper.InterviewSessionQuestionMapper;
import com.demo.usermanagebackend.model.Evaluation;
import com.demo.usermanagebackend.model.EvaluationItem;
import com.demo.usermanagebackend.model.InterviewAnswer;
import com.demo.usermanagebackend.model.InterviewSession;
import com.demo.usermanagebackend.model.InterviewSessionQuestion;
import com.demo.usermanagebackend.model.Question;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 智能评分与报告（M3）
 *
 * 评分完全用规则引擎，不调任何外部大模型，原因有三：
 * 1) 课题要求大模型必须免费、无 GPU 可跑；
 * 2) 同一份答案跑两次必须分差 ≤10 —— 规则引擎是纯确定性计算，分差恒为 0；
 * 3) 评分理由可解释、可复算，答辩时能当场推导。
 *
 * 五个维度各 20 分，共 100 分：
 * 专业知识 = 评分要点关键词命中率
 * 逻辑思维 = 回答里连接词/分层结构的得分率
 * 语言表达 = 作答字数的得分率
 * 岗位匹配 = 关键词命中率 + 作答完整度
 * 应变能力 = 按难度加权的关键词命中率（难题答得好，应变分高）
 */
@Service
public class EvaluationService {

    /** 每个维度满分 */
    private static final int FULL_SCORE = 20;

    private static final int TEACHER_ROLE = 1;

    private static final List<String> DIMENSIONS = Arrays.asList(
            "专业知识", "逻辑思维", "语言表达", "岗位匹配", "应变能力");

    /** 逻辑层次判定用的连接词，命中越多结构分越高 */
    private static final List<String> CONNECTIVES = Arrays.asList(
            "因为", "所以", "首先", "其次", "然后", "最后",
            "例如", "比如", "第一", "第二", "第三", "此外",
            "一方面", "另一方面", "因此", "但是", "不过", "总结", "综上");

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private InterviewMapper interviewMapper;

    @Autowired
    private InterviewAnswerMapper answerMapper;

    @Autowired
    private EvaluationMapper evaluationMapper;

    @Autowired
    private EvaluationItemMapper evaluationItemMapper;

    @Autowired
    private InterviewSessionQuestionMapper sessionQuestionMapper;

    /**
     * 给一场会话打分：写 evaluation + evaluation_item，并把会话置为「已评分」
     * 重复调用会覆盖旧结果（同一答案两次评测结果完全一致）
     */
    @Transactional
    public Evaluation evaluate(InterviewSession session) {
        List<InterviewAnswer> answers = listAnswers(session.getId());
        List<Question> questions = interviewMapper.selectQuestionsByDirection(session.getDirectionId());
        Map<Long, Question> questionMap = questions.stream()
                .collect(Collectors.toMap(Question::getId, q -> q, (a, b) -> a));

        int answered = answers.size();
        int planned = plannedQuestionCount(session.getId());
        int totalQuestions = planned > 0 ? Math.max(planned, answered) : Math.min(10, Math.max(questions.size(), answered));

        double sumKeyword = 0;
        double sumLength = 0;
        double sumStructure = 0;
        double sumWeightedKeyword = 0;
        double sumDifficulty = 0;
        int sumChars = 0;

        for (InterviewAnswer answer : answers) {
            Question question = questionMap.get(answer.getQuestionId());
            Metric metric = metric(question, answer.getAnswerText());

            sumKeyword += metric.keywordRate;
            sumLength += metric.lengthRate;
            sumStructure += metric.structureRate;
            sumChars += metric.charCount;

            int difficulty = question == null || question.getDifficulty() == null ? 2 : question.getDifficulty();
            sumWeightedKeyword += metric.keywordRate * difficulty;
            sumDifficulty += difficulty;
        }

        double avgKeyword = answered == 0 ? 0 : sumKeyword / answered;
        double avgLength = answered == 0 ? 0 : sumLength / answered;
        double avgStructure = answered == 0 ? 0 : sumStructure / answered;
        double avgChars = answered == 0 ? 0 : (double) sumChars / answered;
        double weightedKeyword = sumDifficulty == 0 ? 0 : sumWeightedKeyword / sumDifficulty;
        double completion = totalQuestions == 0 ? 0 : Math.min(1.0, (double) answered / totalQuestions);

        double knowledge = answered == 0 ? 0 : FULL_SCORE * (0.15 + 0.85 * avgKeyword);
        double logic = answered == 0 ? 0 : FULL_SCORE * (0.20 + 0.80 * avgStructure);
        double expression = answered == 0 ? 0 : FULL_SCORE * (0.25 + 0.75 * avgLength);
        double matching = answered == 0 ? 0 : FULL_SCORE * (0.25 + 0.45 * avgKeyword + 0.30 * completion);
        double adaptability = answered == 0 ? 0 : FULL_SCORE * (0.25 + 0.75 * weightedKeyword);

        double total = knowledge + logic + expression + matching + adaptability;

        Map<String, BigDecimal> scores = new LinkedHashMap<>();
        scores.put("专业知识", round1(knowledge));
        scores.put("逻辑思维", round1(logic));
        scores.put("语言表达", round1(expression));
        scores.put("岗位匹配", round1(matching));
        scores.put("应变能力", round1(adaptability));

        Map<String, String> reasons = new LinkedHashMap<>();
        reasons.put("专业知识", String.format("平均命中评分要点 %.0f%%，专业概念覆盖%s",
                avgKeyword * 100, level(avgKeyword, "完整", "基本完整", "不足")));
        reasons.put("逻辑思维", String.format("回答层次%s，结构得分率 %.0f%%",
                level(avgStructure, "清晰", "一般", "较弱"), avgStructure * 100));
        reasons.put("语言表达", String.format("平均每题作答 %.0f 字，表达%s",
                avgChars, level(avgLength, "充实", "适中", "偏简略")));
        reasons.put("岗位匹配", String.format("完整作答 %d/%d 题，考点方向%s一致",
                answered, totalQuestions, level(completion, "高度", "基本", "部分")));
        reasons.put("应变能力", String.format("难题要点命中率 %.0f%%，追问补充能力%s",
                weightedKeyword * 100, level(weightedKeyword, "强", "一般", "待加强")));

        if (answered == 0) {
            reasons.put("专业知识", "本场未作答，不计分");
            reasons.put("逻辑思维", "本场未作答，不计分");
            reasons.put("语言表达", "本场未作答，不计分");
            reasons.put("岗位匹配", "本场未作答，不计分");
            reasons.put("应变能力", "本场未作答，不计分");
        }

        BigDecimal totalScore = round1(total).min(BigDecimal.valueOf(100));
        String summary = summary(totalScore.doubleValue());
        List<String> suggestions = suggestions(avgKeyword, avgLength, avgStructure, completion,
                adaptability, answered, totalQuestions);

        Evaluation evaluation = findBySession(session.getId());
        if (evaluation == null) {
            evaluation = new Evaluation();
            evaluation.setSessionId(session.getId());
            evaluation.setTotalScore(totalScore);
            evaluation.setSummary(summary);
            evaluation.setSuggestions(String.join("\n", suggestions));
            evaluationMapper.insert(evaluation);
        } else {
            evaluation.setTotalScore(totalScore);
            evaluation.setSummary(summary);
            evaluation.setSuggestions(String.join("\n", suggestions));
            evaluationMapper.updateById(evaluation);
            evaluationItemMapper.delete(new LambdaQueryWrapper<EvaluationItem>()
                    .eq(EvaluationItem::getEvaluationId, evaluation.getId()));
        }

        for (String dimension : DIMENSIONS) {
            EvaluationItem item = new EvaluationItem();
            item.setEvaluationId(evaluation.getId());
            item.setDimension(dimension);
            item.setScore(scores.get(dimension));
            item.setReason(reasons.get(dimension));
            evaluationItemMapper.insert(item);
        }

        session.setStatus(InterviewSession.STATUS_EVALUATED);
        session.setTotalScore(totalScore);
        if (session.getEndTime() == null) {
            session.setEndTime(LocalDateTime.now());
        }
        interviewMapper.updateById(session);

        return evaluation;
    }

    /**
     * 报告：只有本人或教师能看；未评分时明确报 404
     */
    public ReportVO report(Long userId, Integer role, Long sessionId) {
        InterviewSession session = requireSession(userId, role, sessionId);
        Evaluation evaluation = findBySession(sessionId);
        if (evaluation == null) {
            throw BusinessException.notFound("该会话尚未生成评测报告，请先结束面试");
        }

        List<EvaluationItem> items = evaluationItemMapper.selectList(
                new LambdaQueryWrapper<EvaluationItem>()
                        .eq(EvaluationItem::getEvaluationId, evaluation.getId())
                        .orderByAsc(EvaluationItem::getId));

        List<ReportItemVO> itemVOs = new ArrayList<>();
        for (String dimension : DIMENSIONS) {
            EvaluationItem matched = items.stream()
                    .filter(i -> dimension.equals(i.getDimension()))
                    .findFirst().orElse(null);
            itemVOs.add(new ReportItemVO(dimension,
                    matched == null ? BigDecimal.ZERO : matched.getScore(),
                    FULL_SCORE,
                    matched == null ? "暂无该维度评分" : matched.getReason()));
        }

        List<String> suggestionList = new ArrayList<>();
        if (evaluation.getSuggestions() != null && !evaluation.getSuggestions().isBlank()) {
            for (String line : evaluation.getSuggestions().split("\n")) {
                if (!line.isBlank()) {
                    suggestionList.add(line.trim());
                }
            }
        }

        return new ReportVO(sessionId, evaluation.getTotalScore(), evaluation.getSummary(),
                suggestionList, itemVOs, keyIssues(session));
    }

    /**
     * 会话详情：基本信息 + 逐题作答（含题干）+ 评测结果
     */
    public Map<String, Object> detail(Long userId, Integer role, Long sessionId) {
        InterviewSession session = requireSession(userId, role, sessionId);
        List<InterviewAnswer> answers = listAnswers(sessionId);
        Map<Long, Question> questionMap = interviewMapper
                .selectQuestionsByDirection(session.getDirectionId()).stream()
                .collect(Collectors.toMap(Question::getId, q -> q, (a, b) -> a));

        List<Map<String, Object>> answerList = new ArrayList<>();
        for (InterviewAnswer answer : answers) {
            Question question = questionMap.get(answer.getQuestionId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("questionId", answer.getQuestionId());
            row.put("sequenceNo", answer.getSequenceNo());
            row.put("content", question == null ? null : question.getContent());
            row.put("answerText", answer.getAnswerText());
            answerList.add(row);
        }

        Map<String, Object> sessionInfo = new LinkedHashMap<>();
        sessionInfo.put("sessionId", session.getId());
        sessionInfo.put("userId", session.getUserId());
        sessionInfo.put("directionId", session.getDirectionId());
        sessionInfo.put("roundNo", session.getRoundNo());
        sessionInfo.put("status", session.getStatus());
        sessionInfo.put("totalScore", session.getTotalScore());
        sessionInfo.put("startTime", session.getStartTime() == null ? null : session.getStartTime().format(DATE_TIME));
        sessionInfo.put("endTime", session.getEndTime() == null ? null : session.getEndTime().format(DATE_TIME));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("session", sessionInfo);
        result.put("answers", answerList);

        Evaluation evaluation = findBySession(sessionId);
        if (evaluation != null) {
            Map<String, Object> evaluationInfo = new LinkedHashMap<>();
            evaluationInfo.put("evaluationId", evaluation.getId());
            evaluationInfo.put("totalScore", evaluation.getTotalScore());
            evaluationInfo.put("summary", evaluation.getSummary());
            evaluationInfo.put("suggestions", evaluation.getSuggestions());
            result.put("evaluation", evaluationInfo);
        } else {
            result.put("evaluation", null);
        }
        return result;
    }

    // ------------------------------------------------------------------ 私有方法

    private InterviewSession requireSession(Long userId, Integer role, Long sessionId) {
        InterviewSession session = interviewMapper.selectById(sessionId);
        if (session == null) {
            throw BusinessException.notFound("会话不存在");
        }
        boolean teacher = Integer.valueOf(TEACHER_ROLE).equals(role);
        if (!teacher && (userId == null || !userId.equals(session.getUserId()))) {
            throw BusinessException.forbidden("无权查看该会话");
        }
        return session;
    }

    private List<InterviewAnswer> listAnswers(Long sessionId) {
        return answerMapper.selectList(new LambdaQueryWrapper<InterviewAnswer>()
                .eq(InterviewAnswer::getSessionId, sessionId)
                .orderByAsc(InterviewAnswer::getSequenceNo));
    }

    private int plannedQuestionCount(Long sessionId) {
        Long count = sessionQuestionMapper.selectCount(new LambdaQueryWrapper<InterviewSessionQuestion>()
                .eq(InterviewSessionQuestion::getSessionId, sessionId));
        return count == null ? 0 : count.intValue();
    }

    /**
     * 单题质量，0~1。面试流程的自适应出题会调用它决定下一题难度。
     */
    public double questionQuality(Question question, String answerText) {
        return metric(question, answerText).quality;
    }

    /**
     * 某场会话的五维得分，供下一轮出题识别薄弱维度。
     */
    public Map<String, BigDecimal> dimensionScores(Long sessionId) {
        Map<String, BigDecimal> scores = new LinkedHashMap<>();
        Evaluation evaluation = findBySession(sessionId);
        if (evaluation == null) {
            return scores;
        }
        List<EvaluationItem> items = evaluationItemMapper.selectList(
                new LambdaQueryWrapper<EvaluationItem>()
                        .eq(EvaluationItem::getEvaluationId, evaluation.getId()));
        for (EvaluationItem item : items) {
            scores.put(item.getDimension(), item.getScore());
        }
        return scores;
    }

    private Evaluation findBySession(Long sessionId) {
        return evaluationMapper.selectOne(new LambdaQueryWrapper<Evaluation>()
                .eq(Evaluation::getSessionId, sessionId)
                .last("LIMIT 1"));
    }

    /**
     * 关键问题：关键词命中率低于 50% 的题，分数最低的三条
     */
    private List<KeyIssueVO> keyIssues(InterviewSession session) {
        List<InterviewAnswer> answers = listAnswers(session.getId());
        Map<Long, Question> questionMap = interviewMapper
                .selectQuestionsByDirection(session.getDirectionId()).stream()
                .collect(Collectors.toMap(Question::getId, q -> q, (a, b) -> a));

        List<KeyIssueVO> issues = new ArrayList<>();
        for (InterviewAnswer answer : answers) {
            Question question = questionMap.get(answer.getQuestionId());
            if (question == null) {
                continue;
            }
            Metric metric = metric(question, answer.getAnswerText());
            if (metric.keywordRate >= 0.5) {
                continue;
            }
            String reason;
            if (QuestionType.isObjective(QuestionType.normalize(question.getQuestionType()))) {
                reason = "客观题答案错误";
            } else if (metric.totalKeywords == 0) {
                reason = "回答过于简略，缺少可评分的要点";
            } else if (metric.hitKeywords == 0) {
                reason = "没有答到关键得分点（0/" + metric.totalKeywords + "）";
            } else {
                reason = "漏掉部分关键得分点（命中 "
                        + metric.hitKeywords + "/" + metric.totalKeywords + "）";
            }
            String issue = truncate(question.getContent(), 26) + "：" + reason;
            issues.add(new KeyIssueVO(question.getId(), issue, round1(metric.quality * FULL_SCORE)));
        }

        return issues.stream()
                .sorted(Comparator.comparing(KeyIssueVO::getScore))
                .limit(3)
                .collect(Collectors.toList());
    }

    /**
     * 单题质量：关键词 60% + 字数 25% + 结构 15%
     */
    private Metric metric(Question question, String answerText) {
        String text = answerText == null ? "" : answerText;
        int charCount = text.replaceAll("\\s", "").length();

        String type = QuestionType.normalize(question == null ? null : question.getQuestionType());
        if (QuestionType.isObjective(type)) {
            boolean correct = isObjectiveCorrect(question, text);
            double rate = correct ? 1.0 : 0.0;
            double lengthRate = correct ? 1.0 : 0.20;
            double structureRate = correct ? 1.0 : 0.20;
            double quality = correct ? 1.0 : 0.0;
            return new Metric(rate, lengthRate, structureRate, quality, charCount,
                    correct ? 1 : 0, 1);
        }

        String normalized = text.toLowerCase();

        List<String> keywords = splitKeywords(question == null ? null : question.getScorePoints());
        int hit = 0;
        for (String keyword : keywords) {
            if (normalized.contains(keyword.toLowerCase())) {
                hit++;
            }
        }
        double keywordRate = keywords.isEmpty() ? 0.5 : (double) hit / keywords.size();

        double lengthRate = lengthRate(charCount);
        double structureRate = structureRate(text, charCount);
        double quality = 0.60 * keywordRate + 0.25 * lengthRate + 0.15 * structureRate;
        return new Metric(keywordRate, lengthRate, structureRate, quality, charCount, hit, keywords.size());
    }

    /**
     * 客观题判分：单选/判断按字母完全相等；多选按集合完全相等（顺序无所谓，不支持漏选得分）。
     */
    private boolean isObjectiveCorrect(Question question, String answerText) {
        if (question == null || question.getCorrectAnswer() == null
                || question.getCorrectAnswer().isBlank()) {
            return false;
        }
        String expected = QuestionValidator.normalizeAnswer(question.getCorrectAnswer());
        String actual = QuestionValidator.normalizeAnswer(answerText);
        if (expected.isEmpty() || actual.isEmpty()) {
            return false;
        }
        if (!expected.contains(",") && !actual.contains(",")) {
            return expected.equals(actual);
        }
        List<String> expectedParts = new ArrayList<>();
        for (String part : expected.split(",")) {
            if (!part.isEmpty() && !expectedParts.contains(part)) {
                expectedParts.add(part);
            }
        }
        List<String> actualParts = new ArrayList<>();
        for (String part : actual.split(",")) {
            if (!part.isEmpty() && !actualParts.contains(part)) {
                actualParts.add(part);
            }
        }
        expectedParts.sort(String::compareTo);
        actualParts.sort(String::compareTo);
        return expectedParts.equals(actualParts);
    }

    private List<String> splitKeywords(String scorePoints) {
        List<String> keywords = new ArrayList<>();
        if (scorePoints == null || scorePoints.isBlank()) {
            return keywords;
        }
        for (String part : scorePoints.split("[，,、;；\n]")) {
            String keyword = part.trim();
            if (!keyword.isEmpty()) {
                keywords.add(keyword);
            }
        }
        return keywords;
    }

    /**
     * 字数得分：15 字以下几乎没内容，80 字以上算讲透了
     */
    private double lengthRate(int chars) {
        if (chars <= 0) {
            return 0;
        }
        if (chars < 15) {
            return 0.20;
        }
        if (chars < 40) {
            return 0.45;
        }
        if (chars < 80) {
            return 0.70;
        }
        if (chars < 150) {
            return 0.90;
        }
        return 1.0;
    }

    /**
     * 结构得分：用到连接词越多越有条理，过短的答案不给高分
     */
    private double structureRate(String text, int charCount) {
        int hits = 0;
        for (String connective : CONNECTIVES) {
            if (text.contains(connective)) {
                hits++;
            }
        }
        double rate = Math.min(1.0, 0.25 + 0.12 * hits);
        if (charCount < 10) {
            rate = Math.min(rate, 0.40);
        }
        return rate;
    }

    private String summary(double total) {
        if (total >= 90) {
            return "表现优秀：评分要点覆盖完整，表达有条理，能结合场景展开。";
        }
        if (total >= 80) {
            return "表现良好：基础扎实，主要考点都能答到，个别细节还可以再深入。";
        }
        if (total >= 70) {
            return "基本合格：方向正确，但要点覆盖和表达层次仍有明显提升空间。";
        }
        if (total >= 60) {
            return "仍有短板：答案偏简略或考点覆盖不足，建议针对薄弱维度专项练习。";
        }
        return "需要加强：回答普遍过于简略或偏离考点，建议先补基础概念再练表达。";
    }

    private List<String> suggestions(double avgKeyword, double avgLength, double avgStructure,
                                     double completion, double adaptability,
                                     int answered, int totalQuestions) {
        List<String> list = new ArrayList<>();
        if (avgLength < 0.70) {
            list.add("回答偏简短：每题至少说 3 句话，先说结论，再讲原因，最后举个例子。");
        }
        if (avgStructure < 0.60) {
            list.add("表达缺少层次：用「首先 / 其次 / 最后」或「结论—原因—举例」组织答案。");
        }
        if (avgKeyword < 0.70) {
            list.add("专业术语覆盖不足：作答时主动带上关键概念，如时间复杂度、隔离级别、索引、幂等。");
        }
        if (completion < 0.80) {
            list.add(String.format("本次只作答 %d/%d 题，建议完整走完再结束，评分会更准确。",
                    answered, totalQuestions));
        }
        if (adaptability < 12) {
            list.add("面对追问略显被动：先确认追问指向，再补一层细节或对比。");
        }
        if (list.size() < 2) {
            list.add("整体表现不错：可以多做几轮模拟，形成稳定的答题节奏。");
        }
        if (list.size() < 2) {
            list.add("建议复盘参考答案，把没答到的要点补进自己的表达里。");
        }
        return list.size() > 5 ? list.subList(0, 5) : list;
    }

    private String level(double rate, String high, String middle, String low) {
        if (rate >= 0.75) {
            return high;
        }
        if (rate >= 0.50) {
            return middle;
        }
        return low;
    }

    private String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "…";
    }

    private BigDecimal round1(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP);
    }

    /** 单题度量结果 */
    private static class Metric {
        private final double keywordRate;
        private final double lengthRate;
        private final double structureRate;
        private final double quality;
        private final int charCount;
        private final int hitKeywords;
        private final int totalKeywords;

        private Metric(double keywordRate, double lengthRate, double structureRate,
                       double quality, int charCount, int hitKeywords, int totalKeywords) {
            this.keywordRate = keywordRate;
            this.lengthRate = lengthRate;
            this.structureRate = structureRate;
            this.quality = quality;
            this.charCount = charCount;
            this.hitKeywords = hitKeywords;
            this.totalKeywords = totalKeywords;
        }
    }
}
