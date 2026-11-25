package com.demo.usermanagebackend.controller;

import com.demo.usermanagebackend.common.Result;
import com.demo.usermanagebackend.dto.AnswerRequest;
import com.demo.usermanagebackend.dto.AnswerVO;
import com.demo.usermanagebackend.dto.FinishVO;
import com.demo.usermanagebackend.dto.NextVO;
import com.demo.usermanagebackend.dto.StartRequest;
import com.demo.usermanagebackend.dto.StartVO;
import com.demo.usermanagebackend.model.User;
import com.demo.usermanagebackend.service.AuthService;
import com.demo.usermanagebackend.service.InterviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 面试流程接口，对应 docs/api.md 第 11~14 条
 */
@RestController
@RequestMapping("/api/interviews")
@Tag(name = "面试流程", description = "开始面试、逐题作答、结束面试")
public class InterviewController {

    @Autowired
    private InterviewService interviewService;

    @Autowired
    private AuthService authService;

    /**
     * POST /api/interviews/start
     */
    @Operation(summary = "开始面试", description = "按岗位方向抽题，创建会话并返回第一题")
    @PostMapping("/start")
    public ResponseEntity<Result<StartVO>> start(
            @RequestBody StartRequest request,
            @RequestAttribute(value = "currentUsername", required = false) String currentUsername) {

        Long userId = currentUserId(currentUsername);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        return ResponseEntity.ok(Result.ok(interviewService.start(userId, request)));
    }

    /**
     * GET /api/interviews/{sessionId}/next?currentSeq=1
     */
    @Operation(summary = "获取下一题", description = "currentSeq 为当前题号，返回下一题；没有下一题时 isLast=true")
    @GetMapping("/{sessionId}/next")
    public ResponseEntity<Result<NextVO>> next(
            @PathVariable Long sessionId,
            @Parameter(description = "当前题号，从 1 开始") @RequestParam(defaultValue = "1") int currentSeq,
            @RequestAttribute(value = "currentUsername", required = false) String currentUsername) {

        Long userId = currentUserId(currentUsername);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        return ResponseEntity.ok(Result.ok(interviewService.next(userId, sessionId, currentSeq)));
    }

    /**
     * POST /api/interviews/{sessionId}/answer
     */
    @Operation(summary = "提交作答", description = "保存答案，命中追问关键词时返回追问与下一题 id")
    @PostMapping("/{sessionId}/answer")
    public ResponseEntity<Result<AnswerVO>> answer(
            @PathVariable Long sessionId,
            @RequestBody AnswerRequest request,
            @RequestAttribute(value = "currentUsername", required = false) String currentUsername) {

        Long userId = currentUserId(currentUsername);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        return ResponseEntity.ok(Result.ok(interviewService.answer(userId, sessionId, request)));
    }

    /**
     * POST /api/interviews/{sessionId}/finish
     */
    @Operation(summary = "结束面试", description = "会话置为已结束；评分与报告在后续接口中生成")
    @PostMapping("/{sessionId}/finish")
    public ResponseEntity<Result<FinishVO>> finish(
            @PathVariable Long sessionId,
            @RequestAttribute(value = "currentUsername", required = false) String currentUsername) {

        Long userId = currentUserId(currentUsername);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        return ResponseEntity.ok(Result.ok(interviewService.finish(userId, sessionId)));
    }

    /**
     * Token 里只有用户名，这里换成用户 id；拿不到返回 null
     */
    private Long currentUserId(String currentUsername) {
        if (currentUsername == null) {
            return null;
        }
        User user = authService.getByUsername(currentUsername);
        return user == null ? null : user.getId();
    }
}
