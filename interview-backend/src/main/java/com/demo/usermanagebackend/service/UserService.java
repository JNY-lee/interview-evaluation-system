package com.demo.usermanagebackend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.demo.usermanagebackend.common.BusinessException;
import com.demo.usermanagebackend.common.PageResult;
import com.demo.usermanagebackend.dto.StudentCreateRequest;
import com.demo.usermanagebackend.dto.UserVO;
import com.demo.usermanagebackend.mapper.UserMapper;
import com.demo.usermanagebackend.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 教师端学生管理：分页、添加、在读/毕业状态切换、班级下拉。
 */
@Service
public class UserService {

    private static final int STUDENT_ROLE = 2;
    private static final int STATUS_ACTIVE = 1;
    private static final int STATUS_GRADUATED = 0;

    @Autowired
    private UserMapper userMapper;

    public PageResult<UserVO> page(String keyword, String className, Integer status,
                                   long pageNum, long pageSize) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        String cls = className == null || className.isBlank() ? null : className.trim();
        Page<UserVO> page = new Page<>(Math.max(1, pageNum), Math.min(Math.max(1, pageSize), 100));
        return PageResult.of(userMapper.selectStudentPage(page, kw, cls, status));
    }

    public UserVO createStudent(StudentCreateRequest request) {
        if (request == null) {
            throw BusinessException.badRequest("学生信息不能为空");
        }
        String username = trim(request.getUsername());
        String password = trim(request.getPassword());
        String realName = trim(request.getRealName());
        String className = trim(request.getClassName());

        if (username == null || username.length() < 3 || username.length() > 50) {
            throw BusinessException.badRequest("登录名长度需为 3~50 个字符");
        }
        if (!username.matches("[A-Za-z0-9_]+")) {
            throw BusinessException.badRequest("登录名只能包含字母、数字和下划线");
        }
        if (password == null || password.length() < 6 || password.length() > 100) {
            throw BusinessException.badRequest("密码长度需为 6~100 个字符");
        }
        if (realName == null || realName.length() > 50) {
            throw BusinessException.badRequest("姓名不能为空且最多 50 个字");
        }
        if (className != null && className.length() > 50) {
            throw BusinessException.badRequest("班级最多 50 个字");
        }
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
        if (exists != null && exists > 0) {
            throw new BusinessException(409, "登录名已存在");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setRealName(realName);
        user.setRole(STUDENT_ROLE);
        user.setStatus(STATUS_ACTIVE);
        user.setClassName(className);
        userMapper.insert(user);
        return toVO(userMapper.selectById(user.getId()));
    }

    public UserVO updateStatus(Long id, Integer status) {
        if (status == null || (status != STATUS_ACTIVE && status != STATUS_GRADUATED)) {
            throw BusinessException.badRequest("状态只能是 1（在读）或 0（毕业/停用）");
        }
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BusinessException.notFound("学生不存在");
        }
        if (!Integer.valueOf(STUDENT_ROLE).equals(user.getRole())) {
            throw BusinessException.badRequest("只能修改学生账号状态");
        }
        user.setStatus(status);
        userMapper.updateById(user);
        return toVO(userMapper.selectById(id));
    }

    public List<String> activeClasses() {
        return userMapper.selectActiveClasses();
    }

    private UserVO toVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRole(user.getRole());
        vo.setClassName(user.getClassName());
        vo.setStatus(user.getStatus());
        vo.setCreatedAt(user.getCreatedAt());
        return vo;
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
