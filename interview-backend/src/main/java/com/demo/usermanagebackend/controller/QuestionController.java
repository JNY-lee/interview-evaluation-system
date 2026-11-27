package com.demo.usermanagebackend.controller;

import com.demo.usermanagebackend.common.PageResult;
import com.demo.usermanagebackend.common.Result;
import com.demo.usermanagebackend.dto.ImportResultVO;
import com.demo.usermanagebackend.dto.QuestionVO;
import com.demo.usermanagebackend.model.Question;
import com.demo.usermanagebackend.model.User;
import com.demo.usermanagebackend.service.AuthService;
import com.demo.usermanagebackend.service.QuestionImportService;
import com.demo.usermanagebackend.service.QuestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 题库接口，对应 docs/api.md 第 5~9 条
 */
@RestController
@RequestMapping("/api/questions")
@Tag(name = "题库管理", description = "面试题增删改查")
public class QuestionController {

    @Autowired
    private QuestionService questionService;

    @Autowired
    private QuestionImportService questionImportService;

    @Autowired
    private AuthService authService;

    /**
     * GET /api/questions/page?directionId=1&difficulty=2&keyword=集合&pageNum=1&pageSize=10
     * 权限：教师（role=1）
     */
    @Operation(summary = "题库分页查询", description = "支持按方向、难度、题干关键词筛选，仅教师可访问")
    @GetMapping("/page")
    public ResponseEntity<?> page(
            @Parameter(description = "岗位方向 id，可不传") @RequestParam(required = false) Long directionId,
            @Parameter(description = "难度 1易/2中/3难，可不传") @RequestParam(required = false) Integer difficulty,
            @Parameter(description = "题干关键词，可不传") @RequestParam(required = false) String keyword,
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") long pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") long pageSize,
            @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {

        ResponseEntity<?> deny = checkTeacher(currentRole);
        if (deny != null) {
            return deny;
        }
        if (pageNum < 1) {
            pageNum = 1;
        }
        if (pageSize < 1 || pageSize > 100) {
            pageSize = 10;
        }
        PageResult<QuestionVO> data = questionService.page(directionId, difficulty, keyword, pageNum, pageSize);
        return ResponseEntity.ok(Result.ok(data));
    }

    /**
     * GET /api/questions/{id} —— 详情，含参考答案与评分要点（教师）
     */
    @Operation(summary = "题目详情", description = "返回题干、参考答案与评分要点，供编辑回填")
    @GetMapping("/{id}")
    public ResponseEntity<?> detail(@PathVariable Long id,
                                    @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {
        ResponseEntity<?> deny = checkTeacher(currentRole);
        if (deny != null) {
            return deny;
        }
        Question question = questionService.detail(id);
        if (question == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Result.error(404, "题目不存在"));
        }
        return ResponseEntity.ok(Result.ok(question));
    }

    /**
     * POST /api/questions —— 新增（教师），成功返回 201
     */
    @Operation(summary = "新增题目", description = "仅教师可操作，成功返回 201")
    @PostMapping
    public ResponseEntity<?> create(@RequestBody Question question,
                                    @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {
        ResponseEntity<?> deny = checkTeacher(currentRole);
        if (deny != null) {
            return deny;
        }
        String error = validate(question);
        if (error != null) {
            return ResponseEntity.badRequest().body(Result.error(400, error));
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(Result.ok(questionService.create(question)));
    }

    /**
     * POST /api/questions/import —— 批量导入（教师）
     * multipart/form-data：file（JSON 文件）+ directionId（目标方向）
     * 返回 { imported, failed, failedRows, errors }，合法行入库、非法行跳过
     */
    @Operation(summary = "批量导入题目",
            description = "上传 JSON 文件，单次最多 200 条；逐行校验，失败行不影响成功行；仅教师可操作")
    @PostMapping("/import")
    public ResponseEntity<?> importQuestions(
            @Parameter(description = "JSON 文件（.json）") @RequestParam(value = "file", required = false) MultipartFile file,
            @Parameter(description = "目标岗位方向 id") @RequestParam(value = "directionId", required = false) Long directionId,
            @RequestAttribute(value = "currentRole", required = false) Integer currentRole,
            @RequestAttribute(value = "currentUsername", required = false) String currentUsername) {

        ResponseEntity<?> deny = checkTeacher(currentRole);
        if (deny != null) {
            return deny;
        }
        User operator = currentUsername == null ? null : authService.getByUsername(currentUsername);
        if (operator == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        ImportResultVO result = questionImportService.importQuestions(file, directionId, operator.getId());
        return ResponseEntity.ok(Result.ok(result));
    }

    /**
     * PUT /api/questions/{id} —— 修改（教师）
     */
    @Operation(summary = "修改题目", description = "仅教师可操作，返回更新后的题目")
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Question question,
                                    @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {
        ResponseEntity<?> deny = checkTeacher(currentRole);
        if (deny != null) {
            return deny;
        }
        String error = validate(question);
        if (error != null) {
            return ResponseEntity.badRequest().body(Result.error(400, error));
        }
        if (questionService.detail(id) == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Result.error(404, "题目不存在"));
        }
        return ResponseEntity.ok(Result.ok(questionService.update(id, question)));
    }

    /**
     * DELETE /api/questions/{id}（教师）
     */
    @Operation(summary = "删除题目", description = "仅教师可操作")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id,
                                    @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {
        ResponseEntity<?> deny = checkTeacher(currentRole);
        if (deny != null) {
            return deny;
        }
        if (!questionService.remove(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Result.error(404, "题目不存在"));
        }
        return ResponseEntity.ok(Result.ok());
    }

    private ResponseEntity<?> checkTeacher(Integer currentRole) {
        if (currentRole == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        if (currentRole != 1) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Result.error(403, "仅教师可访问题库管理"));
        }
        return null;
    }

    private String validate(Question question) {
        if (question.getDirectionId() == null) {
            return "岗位方向不能为空";
        }
        if (question.getContent() == null || question.getContent().isBlank()) {
            return "题干不能为空";
        }
        return null;
    }
}
