package com.demo.usermanagebackend.controller;

import com.demo.usermanagebackend.common.PageResult;
import com.demo.usermanagebackend.common.Result;
import com.demo.usermanagebackend.dto.StudentCreateRequest;
import com.demo.usermanagebackend.dto.UserVO;
import com.demo.usermanagebackend.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 教师端学生管理接口。
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "学生管理", description = "教师添加学生、修改在读/毕业状态")
public class UserController {

    @Autowired
    private UserService userService;

    @Operation(summary = "学生分页", description = "教师按姓名/登录名、班级、状态筛选学生")
    @GetMapping("/page")
    public ResponseEntity<?> page(
            @Parameter(description = "登录名或姓名关键词") @RequestParam(required = false) String keyword,
            @Parameter(description = "班级") @RequestParam(required = false) String className,
            @Parameter(description = "状态：1在读 0毕业/停用") @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {
        ResponseEntity<?> deny = checkTeacher(currentRole);
        if (deny != null) {
            return deny;
        }
        PageResult<UserVO> data = userService.page(keyword, className, status, pageNum, pageSize);
        return ResponseEntity.ok(Result.ok(data));
    }

    @Operation(summary = "添加学生", description = "教师新增学生账号，默认在读")
    @PostMapping
    public ResponseEntity<?> create(@RequestBody StudentCreateRequest request,
                                    @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {
        ResponseEntity<?> deny = checkTeacher(currentRole);
        if (deny != null) {
            return deny;
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(Result.ok(userService.createStudent(request)));
    }

    @Operation(summary = "修改学生状态", description = "1 在读，0 毕业/停用；毕业学生不能登录，不计入班级统计")
    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(
            @PathVariable Long id,
            @Parameter(description = "1在读 0毕业/停用") @RequestParam Integer status,
            @RequestAttribute(value = "currentRole", required = false) Integer currentRole) {
        ResponseEntity<?> deny = checkTeacher(currentRole);
        if (deny != null) {
            return deny;
        }
        return ResponseEntity.ok(Result.ok(userService.updateStatus(id, status)));
    }

    @Operation(summary = "班级列表", description = "当前在读学生用到的班级，供班级统计下拉使用")
    @GetMapping("/classes")
    public ResponseEntity<?> classes(@RequestAttribute(value = "currentRole", required = false) Integer currentRole) {
        ResponseEntity<?> deny = checkTeacher(currentRole);
        if (deny != null) {
            return deny;
        }
        List<String> classes = userService.activeClasses();
        return ResponseEntity.ok(Result.ok(classes));
    }

    private ResponseEntity<?> checkTeacher(Integer currentRole) {
        if (currentRole == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.error(401, "未登录或登录已过期"));
        }
        if (currentRole != 1) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Result.error(403, "仅教师可管理学生"));
        }
        return null;
    }
}
