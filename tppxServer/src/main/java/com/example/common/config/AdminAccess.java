package com.example.common.config;

import com.example.entity.Account;
import com.example.exception.CustomException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

public final class AdminAccess {
    public static boolean isAdmin(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object account = session == null ? null : session.getAttribute("user");
        return account instanceof Account && ((Account) account).getId() != null
                && "管理员".equals(((Account) account).getLevel());
    }

    public static void require(HttpServletRequest request) {
        if (!isAdmin(request)) throw new CustomException("FORBIDDEN", "需要管理员权限");
    }

    private AdminAccess() {}
}
