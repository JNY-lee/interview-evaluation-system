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
}
