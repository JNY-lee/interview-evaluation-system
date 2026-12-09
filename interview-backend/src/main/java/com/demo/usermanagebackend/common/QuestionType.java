package com.demo.usermanagebackend.common;

/**
 * 题型常量与判断。数据库存英文枚举，前端按钮显示中文。
 */
public final class QuestionType {

    public static final String SINGLE_CHOICE = "SINGLE_CHOICE";
    public static final String MULTIPLE_CHOICE = "MULTIPLE_CHOICE";
    public static final String TRUE_FALSE = "TRUE_FALSE";
    public static final String SHORT_ANSWER = "SHORT_ANSWER";

    private QuestionType() {
    }

    public static boolean isObjective(String type) {
        return SINGLE_CHOICE.equals(type) || MULTIPLE_CHOICE.equals(type) || TRUE_FALSE.equals(type);
    }

    public static boolean isValid(String type) {
        return SINGLE_CHOICE.equals(type) || MULTIPLE_CHOICE.equals(type)
                || TRUE_FALSE.equals(type) || SHORT_ANSWER.equals(type);
    }

    public static String normalize(String type) {
        if (type == null || type.isBlank()) {
            return SHORT_ANSWER;
        }
        String value = type.trim().toUpperCase();
        return isValid(value) ? value : SHORT_ANSWER;
    }

    public static String label(String type) {
        if (SINGLE_CHOICE.equals(type)) {
            return "单选题";
        }
        if (MULTIPLE_CHOICE.equals(type)) {
            return "多选题";
        }
        if (TRUE_FALSE.equals(type)) {
            return "判断题";
        }
        return "简答题";
    }
}
