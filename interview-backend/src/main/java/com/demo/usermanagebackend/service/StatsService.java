package com.demo.usermanagebackend.service;

import com.demo.usermanagebackend.mapper.StatsMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 统计服务：个人能力趋势、班级统计
 */
@Service
public class StatsService {

    private static final List<String> DIMENSION_ORDER = Arrays.asList(
            "专业知识", "逻辑思维", "语言表达", "岗位匹配", "应变能力");

    private static final DateTimeFormatter MONTH_DAY = DateTimeFormatter.ofPattern("MM-dd");

    @Autowired
    private StatsMapper statsMapper;

    /**
     * 个人趋势：{"dates":["11-10",...], "scores":[76.5,...], "dimensions":{"专业知识":[16,17.5],...}}
     */
    public Map<String, Object> trend(Long userId, Long directionId) {
        List<Map<String, Object>> sessions = statsMapper.selectTrendSessions(userId, directionId);
        List<Map<String, Object>> items = statsMapper.selectTrendDimensions(userId, directionId);

        // 按 sessionId 归拢维度分
        Map<Long, Map<String, Object>> perSession = new HashMap<>();
        for (Map<String, Object> row : items) {
            Long sid = toLong(row.get("sessionId"));
            if (sid == null) {
                continue;
            }
            perSession.computeIfAbsent(sid, k -> new HashMap<>())
                    .put(String.valueOf(row.get("dimension")), row.get("score"));
        }

        List<String> dates = new ArrayList<>();
        List<Object> scores = new ArrayList<>();
        List<Long> sessionIds = new ArrayList<>();
        for (Map<String, Object> row : sessions) {
            dates.add(formatDate(row.get("startTime")));
            scores.add(row.get("totalScore"));
            sessionIds.add(toLong(row.get("sessionId")));
        }

        // 固定五项维度，缺的补 null，保证数组长度和 dates 一致
        Set<String> dimensions = new LinkedHashSet<>(DIMENSION_ORDER);
        for (Map<String, Object> row : items) {
            dimensions.add(String.valueOf(row.get("dimension")));
        }
        Map<String, List<Object>> dimensionMap = new LinkedHashMap<>();
        for (String dimension : dimensions) {
            List<Object> values = new ArrayList<>();
            for (Long sid : sessionIds) {
                Map<String, Object> item = perSession.get(sid);
                values.add(item == null ? null : item.get(dimension));
            }
            dimensionMap.put(dimension, values);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("dates", dates);
        result.put("scores", scores);
        result.put("dimensions", dimensionMap);
        return result;
    }

    /**
     * 班级统计：
     * {"studentCount":5,"avgScore":79.2,"dimensionAvg":{"专业知识":16.8,...},
     *  "distribution":[{"range":"60以下","count":0},...]}
     */
    public Map<String, Object> classStats(String className, Long directionId) {
        int studentCount = statsMapper.countStudents(className);
        List<Map<String, Object>> scoreRows = statsMapper.selectClassScores(className, directionId);

        double total = 0;
        int scored = 0;
        int below60 = 0, s60 = 0, s70 = 0, s80 = 0, s90 = 0;
        for (Map<String, Object> row : scoreRows) {
            Object value = row.get("totalScore");
            if (!(value instanceof Number)) {
                continue;
            }
            double score = ((Number) value).doubleValue();
            total += score;
            scored++;
            if (score < 60) {
                below60++;
            } else if (score < 70) {
                s60++;
            } else if (score < 80) {
                s70++;
            } else if (score < 90) {
                s80++;
            } else {
                s90++;
            }
        }

        Map<String, Object> dimensionAvg = new LinkedHashMap<>();
        for (Map<String, Object> row : statsMapper.selectClassDimensionAvg(className, directionId)) {
            Object value = row.get("avgScore");
            if (value instanceof Number) {
                dimensionAvg.put(String.valueOf(row.get("dimension")),
                        round1(((Number) value).doubleValue()));
            }
        }

        List<Map<String, Object>> distribution = new ArrayList<>();
        distribution.add(distributionItem("60以下", below60));
        distribution.add(distributionItem("60-69", s60));
        distribution.add(distributionItem("70-79", s70));
        distribution.add(distributionItem("80-89", s80));
        distribution.add(distributionItem("90以上", s90));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentCount", studentCount);
        result.put("avgScore", scored == 0 ? null : round1(total / scored));
        result.put("evaluatedCount", scored);
        result.put("dimensionAvg", dimensionAvg);
        result.put("distribution", distribution);
        return result;
    }

    private Map<String, Object> distributionItem(String range, int count) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("range", range);
        item.put("count", count);
        return item;
    }

    private Double round1(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private Long toLong(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : null;
    }

    private String formatDate(Object value) {
        if (value instanceof Timestamp) {
            return ((Timestamp) value).toLocalDateTime().format(MONTH_DAY);
        }
        if (value instanceof LocalDateTime) {
            return ((LocalDateTime) value).format(MONTH_DAY);
        }
        return value == null ? "" : String.valueOf(value);
    }
}
