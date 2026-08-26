package com.innflow.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.innflow.common.AuthUser;
import com.innflow.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.HashMap;
import java.util.Map;

public class AuthInterceptor implements HandlerInterceptor {

    public static final String CURRENT_USER_ATTR = "currentUser";

    private final AuthService authService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AuthInterceptor(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            writeError(response, HttpStatus.UNAUTHORIZED, "未登录或登录已过期");
            return false;
        }
        String token = authHeader.substring(7).trim();
        AuthUser user = authService.resolveToken(token);
        if (user == null) {
            writeError(response, HttpStatus.UNAUTHORIZED, "登录令牌无效，请重新登录");
            return false;
        }
        request.setAttribute(CURRENT_USER_ATTR, user);
        return true;
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message) throws Exception {
        response.setStatus(status.value());
        response.setContentType("application/json;charset=UTF-8");
        Map<String, Object> body = new HashMap<>();
        body.put("code", status.value());
        body.put("message", message);
        objectMapper.writeValue(response.getWriter(), body);
    }
}
