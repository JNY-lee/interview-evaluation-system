package com.demo.usermanagebackend.service;

import com.demo.usermanagebackend.common.BusinessException;
import com.demo.usermanagebackend.common.QuestionType;
import com.demo.usermanagebackend.common.QuestionValidator;
import com.demo.usermanagebackend.dto.ImportErrorVO;
import com.demo.usermanagebackend.dto.ImportResultVO;
import com.demo.usermanagebackend.mapper.DirectionMapper;
import com.demo.usermanagebackend.mapper.QuestionImportLogMapper;
import com.demo.usermanagebackend.model.Question;
import com.demo.usermanagebackend.model.QuestionImportLog;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * 题库批量导入：JSON 数组，逐行校验，合法行入库、非法行跳过，最后写导入日志。
 * 不整体回滚，符合需求文档 M1-5。
 */
@Service
public class QuestionImportService {

    private static final int MAX_ROWS = 200;
    private static final int MAX_SCORE_POINTS_LENGTH = 255;
    private static final int MAX_CATEGORY_LENGTH = 30;

    @Autowired
    private QuestionService questionService;

    @Autowired
    private DirectionMapper directionMapper;

    @Autowired
    private QuestionImportLogMapper importLogMapper;

    @Autowired
    private ObjectMapper objectMapper;

    public ImportResultVO importQuestions(MultipartFile file, Long directionId, Long operatorId) {
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("请选择要导入的 JSON 文件");
        }
        if (directionId == null) {
            throw BusinessException.badRequest("请选择目标岗位方向");
        }
        if (directionMapper.selectById(directionId) == null) {
            throw BusinessException.badRequest("岗位方向不存在");
        }

        String fileName = safeFileName(file.getOriginalFilename());
        if (!fileName.toLowerCase().endsWith(".json")) {
            throw BusinessException.badRequest("仅支持 JSON 文件（.json）");
        }

        JsonNode rows = readRows(file);
        if (rows.size() == 0) {
            throw BusinessException.badRequest("文件中没有题目");
        }
        if (rows.size() > MAX_ROWS) {
            throw BusinessException.badRequest("单次最多导入 " + MAX_ROWS + " 条，当前 " + rows.size() + " 条");
        }

        int imported = 0;
        List<Integer> failedRows = new ArrayList<>();
        List<ImportErrorVO> errors = new ArrayList<>();

        for (int i = 0; i < rows.size(); i++) {
            int rowNo = i + 1;
            JsonNode node = rows.get(i);
            Question question = new Question();
            question.setDirectionId(directionId);
            question.setContent(text(node, "content"));
            question.setCategory(text(node, "category"));
            question.setQuestionType(text(node, "questionType"));
            question.setOptions(optionsText(node));
            question.setCorrectAnswer(text(node, "correctAnswer"));
            question.setReferenceAnswer(emptyIfNull(text(node, "referenceAnswer")));
            question.setScorePoints(emptyIfNull(text(node, "scorePoints")));
            question.setDifficulty(integer(node, "difficulty"));

            String reason = checkRow(question);
            if (reason != null) {
                failedRows.add(rowNo);
                errors.add(new ImportErrorVO(rowNo, reason));
                continue;
            }
            questionService.create(question);
            imported++;
        }

        QuestionImportLog log = new QuestionImportLog();
        log.setOperatorId(operatorId);
        log.setFileName(fileName);
        log.setImportCount(imported);
        importLogMapper.insert(log);

        ImportResultVO result = new ImportResultVO();
        result.setImported(imported);
        result.setFailed(errors.size());
        result.setFailedRows(failedRows);
        result.setErrors(errors);
        return result;
    }

    private JsonNode readRows(MultipartFile file) {
        JsonNode root;
        try (InputStream in = file.getInputStream()) {
            root = objectMapper.readTree(in);
        } catch (IOException e) {
            throw BusinessException.badRequest("JSON 解析失败，请检查文件格式");
        }
        if (root == null) {
            throw BusinessException.badRequest("JSON 内容为空");
        }
        JsonNode rows = root.isArray() ? root : root.get("questions");
        if (rows == null || !rows.isArray()) {
            throw BusinessException.badRequest("JSON 顶层必须是数组，或 {\"questions\":[...]}");
        }
        return rows;
    }

    private String checkRow(Question question) {
        String typeError = QuestionValidator.validate(question);
        if (typeError != null) {
            return typeError;
        }
        if (question.getCategory() != null && question.getCategory().length() > MAX_CATEGORY_LENGTH) {
            return "分类最多 " + MAX_CATEGORY_LENGTH + " 个字";
        }
        if (question.getScorePoints() != null && question.getScorePoints().length() > MAX_SCORE_POINTS_LENGTH) {
            return "评分要点最多 " + MAX_SCORE_POINTS_LENGTH + " 个字";
        }
        if (question.getDifficulty() != null
                && (question.getDifficulty() < 1 || question.getDifficulty() > 3)) {
            return "难度只能是 1（易）/ 2（中）/ 3（难）";
        }
        return null;
    }

    /**
     * 兼容两种导入写法：
     * "options": ["A. 数组", "B. 链表"]  或  "options": "A. 数组\nB. 链表"
     */
    private String optionsText(JsonNode node) {
        JsonNode value = node == null ? null : node.get("options");
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isArray()) {
            ArrayNode array = (ArrayNode) value;
            try {
                return objectMapper.writeValueAsString(array);
            } catch (JsonProcessingException e) {
                throw BusinessException.badRequest("options 选项格式无法解析");
            }
        }
        String text = value.asText();
        return text == null ? null : text.trim();
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        String text = value.asText();
        return text == null ? null : text.trim();
    }

    private Integer integer(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        if (value.isInt() || value.isLong()) {
            return value.asInt();
        }
        try {
            return Integer.valueOf(value.asText().trim());
        } catch (NumberFormatException e) {
            return -1; // 交给 checkRow 报"难度只能是 1/2/3"
        }
    }

    private String emptyIfNull(String value) {
        return value == null ? "" : value;
    }

    private String safeFileName(String original) {
        String name = original == null || original.isBlank() ? "questions.json" : original.trim();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        return name.length() > 100 ? name.substring(name.length() - 100) : name;
    }
}
