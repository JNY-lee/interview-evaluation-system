package com.demo.usermanagebackend.interceptor;

import com.demo.usermanagebackend.mapper.UserMapper;
import com.demo.usermanagebackend.model.User;
import com.demo.usermanagebackend.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 拦截器：校验需要认证的接口
 */
@Component
public class JwtRequestFilter implements HandlerInterceptor {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserMapper userMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // 1. 浏览器跨域预检请求不带 Authorization，直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 2. 从请求头取 Authorization
        final String authorizationHeader = request.getHeader("Authorization");

        String username = null;
        String jwt = null;
        Integer role = null;

        // 3. 必须是 Bearer 开头
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            jwt = authorizationHeader.substring(7);
            try {
                username = jwtUtil.extractUsername(jwt);
                role = jwtUtil.extractRole(jwt);
            } catch (Exception e) {
                username = null;
            }
        }

        // 4. 用户名解析成功且 Token 有效才放行，否则返回 401
        if (username != null && jwtUtil.validateToken(jwt)) {
            User user = userMapper.selectByUsername(username);
            if (user == null || (user.getStatus() != null && user.getStatus() == 0)) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"code\":401,\"message\":\"该账号已毕业或已停用，请联系教师\",\"data\":null}");
                return false;
            }
            // 把当前用户信息放进 request，Controller 用 @RequestAttribute 取
            request.setAttribute("currentUsername", username);
            request.setAttribute("currentRole", role);
            return true;
        }

        // 返回 JSON 格式的 401，前端 request.js 能直接读到 message
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"message\":\"未登录或登录已过期\",\"data\":null}");
        return false;
    }
}
