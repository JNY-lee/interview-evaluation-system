package com.demo.usermanagebackend.controller;

import com.demo.usermanagebackend.common.Result;
import com.demo.usermanagebackend.model.User;
import com.demo.usermanagebackend.service.AuthService;
import com.demo.usermanagebackend.service.StatsService;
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

import java.util.Map;

/**
 * 统计接口，对应 docs/api.md 第 18、19 条
 */
@RestController
@RequestMapping("/api/stats")
@Tag(name = "统计", description = "个人能力趋势与班级统计")
public class StatsController {

    @Autowired
    private StatsService statsService;

    @Autowired
    private AuthService authService;

    /**
     * GET /api/stats/trend?userId=3&directionId=1
     * 学生查自己（userId 可省略）；教师必须指定 userId
     */
    @Operation(summary = "个人能力趋势", description = "返回日期、总分序列与五项维度分数序列")
    @GetMapping("/trend")
    public ResponseEntity<?> trend(
            @Parameter(description = "学生 id，学生本人可省略") @RequestParam(required = false) Long userId,
            @Parameter(description = "岗位方向 id，可不传") @RequestParam(required = false) Long directionId,
            @RequestAttribute(value = "currentUsername", required = false) String currentUsername,
            @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {

        if (currentUsername == null || currentRole == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        Long targetUserId = userId;
        if (currentRole == 2 || targetUserId == null) {
            User current = authService.getByUsername(currentUsername);
            if (current == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "用户不存在"));
            }
            targetUserId = current.getId();
        }
        return ResponseEntity.ok(Result.ok(statsService.trend(targetUserId, directionId)));
    }

    /**
     * GET /api/stats/class?className=25软件技术3班&directionId=1（教师）
     */
    @Operation(summary = "班级统计", description = "学生人数、平均分、维度均分与分数分布，仅教师可访问")
    @GetMapping("/class")
    public ResponseEntity<?> classStats(
            @Parameter(description = "班级名称，可不传") @RequestParam(required = false) String className,
            @Parameter(description = "岗位方向 id，可不传") @RequestParam(required = false) Long directionId,
            @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {

        if (currentRole == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        if (currentRole != 1) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Result.error(403, "仅教师可查看班级统计"));
        }
        Map<String, Object> data = statsService.classStats(className, directionId);
        return ResponseEntity.ok(Result.ok(data));
    }
}
