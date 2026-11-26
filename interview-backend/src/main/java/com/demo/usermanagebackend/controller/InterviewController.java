package com.demo.usermanagebackend.controller;

import com.demo.usermanagebackend.common.PageResult;
import com.demo.usermanagebackend.common.Result;
import com.demo.usermanagebackend.dto.AnswerRequest;
import com.demo.usermanagebackend.dto.AnswerVO;
import com.demo.usermanagebackend.dto.FinishVO;
import com.demo.usermanagebackend.dto.HistoryVO;
import com.demo.usermanagebackend.dto.NextVO;
import com.demo.usermanagebackend.dto.ReportVO;
import com.demo.usermanagebackend.dto.StartRequest;
import com.demo.usermanagebackend.dto.StartVO;
import com.demo.usermanagebackend.model.User;
import com.demo.usermanagebackend.service.AuthService;
import com.demo.usermanagebackend.service.EvaluationService;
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

import java.util.Map;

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
    private EvaluationService evaluationService;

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
    @Operation(summary = "结束面试", description = "自动完成五维评分并写入评测结果，返回总分与报告 id")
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
     * GET /api/interviews/{sessionId}/report
     */
    @Operation(summary = "获取评测报告", description = "返回总分、五项指标、改进建议与关键问题；本人或教师可见")
    @GetMapping("/{sessionId}/report")
    public ResponseEntity<Result<ReportVO>> report(
            @PathVariable Long sessionId,
            @RequestAttribute(value = "currentUsername", required = false) String currentUsername,
            @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {

        Long userId = currentUserId(currentUsername);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        return ResponseEntity.ok(Result.ok(evaluationService.report(userId, currentRole, sessionId)));
    }

    /**
     * GET /api/interviews/history?pageNum=1&pageSize=10
     */
    @Operation(summary = "历史记录", description = "学生只查自己；教师可传 userId 查指定学生，不传则查全部")
    @GetMapping("/history")
    public ResponseEntity<Result<PageResult<HistoryVO>>> history(
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") int pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int pageSize,
            @Parameter(description = "教师可按学生 id 过滤") @RequestParam(required = false) Long userId,
            @RequestAttribute(value = "currentUsername", required = false) String currentUsername,
            @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {

        Long currentUserId = currentUserId(currentUsername);
        if (currentUserId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        return ResponseEntity.ok(Result.ok(
                interviewService.history(currentUserId, currentRole, userId, pageNum, pageSize)));
    }

    /**
     * GET /api/interviews/{sessionId}/detail
     */
    @Operation(summary = "会话详情", description = "会话信息 + 逐题作答（含题干）+ 评测结果；本人或教师可见")
    @GetMapping("/{sessionId}/detail")
    public ResponseEntity<Result<Map<String, Object>>> detail(
            @PathVariable Long sessionId,
            @RequestAttribute(value = "currentUsername", required = false) String currentUsername,
            @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {

        Long userId = currentUserId(currentUsername);
        if (userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        return ResponseEntity.ok(Result.ok(evaluationService.detail(userId, currentRole, sessionId)));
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
