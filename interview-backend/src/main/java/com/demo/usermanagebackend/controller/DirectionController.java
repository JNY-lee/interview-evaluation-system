package com.demo.usermanagebackend.controller;

import com.demo.usermanagebackend.common.Result;
import com.demo.usermanagebackend.dto.DirectionVO;
import com.demo.usermanagebackend.service.DirectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestAttribute;
import com.demo.usermanagebackend.model.JobDirection;

import java.util.List;

/**
 * 岗位方向接口，对应 docs/api.md 第 3 条
 */
@RestController
@RequestMapping("/api/directions")
@Tag(name = "岗位方向", description = "面试岗位方向列表")
public class DirectionController {

    @Autowired
    private DirectionService directionService;

    /**
     * GET /api/directions
     * 无入参，返回数组，每项带 questionCount（该方向题目数）
     */
    @Operation(summary = "岗位方向列表", description = "返回全部岗位方向，含每个方向的题目数量")
    @GetMapping
    public Result<List<DirectionVO>> list() {
        return Result.ok(directionService.listAll());
    }

    @Operation(summary = "新增岗位方向", description = "仅教师可操作，成功返回 201")
    @PostMapping
    public ResponseEntity<?> create(@RequestBody JobDirection direction,
                                    @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {

        if (currentRole == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Result.error(401, "未登录或登录已过期"));
        }
        if (currentRole != 1) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Result.error(403, "仅教师可维护岗位方向"));
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Result.ok(directionService.create(direction)));
    }
}
