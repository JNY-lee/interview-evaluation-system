package com.demo.usermanagebackend.common;

import com.demo.usermanagebackend.model.Question;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 题目字段校验：题型、选项、正确答案必须自洽。
 * 题库新增/编辑和批量导入共用，避免两边校验口径不一致。
 */
public final class QuestionValidator {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final int MAX_OPTIONS = 6;

    private QuestionValidator() {
    }

    public static String validate(Question question) {
        if (question.getDirectionId() == null) {
            return "岗位方向不能为空";
        }
        if (question.getContent() == null || question.getContent().isBlank()) {
            return "题干不能为空";
        }

        String rawType = question.getQuestionType();
        if (rawType != null && !rawType.isBlank() && !QuestionType.isValid(rawType.trim().toUpperCase(Locale.ROOT))) {
            return "题型只能是 SINGLE_CHOICE / MULTIPLE_CHOICE / TRUE_FALSE / SHORT_ANSWER";
        }
        String type = QuestionType.normalize(rawType);

        if (QuestionType.isObjective(type)) {
            List<String> options = parseOptions(question.getOptions());
            if (QuestionType.TRUE_FALSE.equals(type) && options.isEmpty()) {
                options = new ArrayList<>();
                options.add("A. 对");
                options.add("B. 错");
            }
            if (options.size() < 2) {
                return "选择题至少需要 2 个选项";
            }
            if (options.size() > MAX_OPTIONS) {
                return "选择题最多 " + MAX_OPTIONS + " 个选项";
            }
            for (int i = 0; i < options.size(); i++) {
                if (options.get(i) == null || options.get(i).isBlank()) {
                    return "第 " + (i + 1) + " 个选项不能为空";
                }
            }

            String answer = normalizeAnswer(question.getCorrectAnswer());
            if (answer.isEmpty()) {
                return "客观题必须填写正确答案";
            }
            String[] parts = answer.split(",");
            List<String> letters = new ArrayList<>();
            for (String part : parts) {
                if (part.isEmpty()) {
                    continue;
                }
                if (part.length() != 1 || part.charAt(0) < 'A' || part.charAt(0) >= 'A' + options.size()) {
                    return "正确答案必须是选项字母，如 A 或 A,C";
                }
                if (!letters.contains(part)) {
                    letters.add(part);
                }
            }
            if (QuestionType.SINGLE_CHOICE.equals(type) && letters.size() != 1) {
                return "单选题只能有一个正确答案";
            }
            if (QuestionType.TRUE_FALSE.equals(type) && (options.size() != 2 || letters.size() != 1)) {
                return "判断题必须是两个选项且只有一个正确答案";
            }
            if (QuestionType.MULTIPLE_CHOICE.equals(type) && letters.size() < 1) {
                return "多选题至少选择一个正确答案";
            }
        }
        return null;
    }

    public static List<String> parseOptions(String options) {
        List<String> result = new ArrayList<>();
        if (options == null || options.isBlank()) {
            return result;
        }
        try {
            List<String> parsed = MAPPER.readValue(options, new TypeReference<List<String>>() {
            });
            if (parsed != null) {
                for (String item : parsed) {
                    if (item != null && !item.isBlank()) {
                        result.add(item.trim());
                    }
                }
            }
        } catch (Exception ignored) {
            // 兼容历史数据：每行一个选项
            for (String line : options.split("\\r?\\n")) {
                if (!line.isBlank()) {
                    result.add(line.trim());
                }
            }
        }
        return result;
    }

    public static String normalizeAnswer(String answer) {
        if (answer == null) {
            return "";
        }
        return answer.toUpperCase(Locale.ROOT)
                .replace("，", ",")
                .replace("、", ",")
                .replace("；", ",")
                .replace(";", ",")
                .replace(" ", "")
                .trim();
    }
}
