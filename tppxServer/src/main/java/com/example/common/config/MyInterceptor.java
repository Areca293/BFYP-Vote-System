package com.example.common.config;

import com.example.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class MyInterceptor implements HandlerInterceptor {
    private final ObjectMapper json;

    public MyInterceptor(ObjectMapper json) {
        this.json = json;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = request.getServletPath();
        if (!AdminAccess.isAdmin(request)) {
            if (path.startsWith("/end/page/")) {
                response.sendRedirect("/end/page/login.html");
                return false;
            }
            return reject(response, "FORBIDDEN", "需要管理员权限");
        }
        if (path.startsWith("/scoreInfo/") || isLegacyPollWrite(path, request.getMethod())) {
            return reject(response, "RETIRED", "请使用投票管理的新入口，历史记录仅供查阅");
        }
        return true;
    }

    private boolean isLegacyPollWrite(String path, String method) {
        boolean legacy = path.equals("/toupiaobiaotiInfo") || path.startsWith("/toupiaobiaotiInfo/")
                || path.equals("/xuanxiangInfo") || path.startsWith("/xuanxiangInfo/");
        return legacy && (!"GET".equals(method) || path.contains("/changeStatus/"));
    }

    private boolean reject(HttpServletResponse response, String code, String message) throws Exception {
        response.setContentType("application/json;charset=UTF-8");
        json.writeValue(response.getOutputStream(), Result.error(code, message));
        return false;
    }
}
