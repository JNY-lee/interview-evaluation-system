package com.demo.usermanagebackend.controller;

import com.demo.usermanagebackend.common.PageResult;
import com.demo.usermanagebackend.common.Result;
import com.demo.usermanagebackend.dto.QuestionVO;
import com.demo.usermanagebackend.service.QuestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 题库接口，对应 docs/api.md 第 5 条（本期先做分页查询）
 */
@RestController
@RequestMapping("/api/questions")
@Tag(name = "题库管理", description = "面试题分页查询")
public class QuestionController {

    @Autowired
    private QuestionService questionService;

    /**
     * GET /api/questions/page?directionId=1&difficulty=2&keyword=集合&pageNum=1&pageSize=10
     * 权限：教师（role=1）
     */
    @Operation(summary = "题库分页查询", description = "支持按方向、难度、题干关键词筛选，仅教师可访问")
    @GetMapping("/page")
    public ResponseEntity<Result<PageResult<QuestionVO>>> page(
            @Parameter(description = "岗位方向 id，可不传") @RequestParam(required = false) Long directionId,
            @Parameter(description = "难度 1易/2中/3难，可不传") @RequestParam(required = false) Integer difficulty,
            @Parameter(description = "题干关键词，可不传") @RequestParam(required = false) String keyword,
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") long pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") long pageSize,
            @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {

        if (currentRole == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        if (currentRole != 1) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Result.error(403, "仅教师可访问题库管理"));
        }
        if (pageNum < 1) {
            pageNum = 1;
        }
        if (pageSize < 1 || pageSize > 100) {
            pageSize = 10;
        }
        return ResponseEntity.ok(Result.ok(questionService.page(directionId, difficulty, keyword, pageNum, pageSize)));
    }
}
