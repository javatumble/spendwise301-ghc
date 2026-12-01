package com.spendwise.security;

import com.fasterxml.jackson.databind.ObjectMapper;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Map;

public class AuthenticationFilter implements Filter {

    public static final String SESSION_USER = "spendwise.user";
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        String path = httpRequest.getRequestURI().substring(httpRequest.getContextPath().length());

        if (isPublic(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = httpRequest.getSession(false);
        SessionUser user = session == null ? null : (SessionUser) session.getAttribute(SESSION_USER);
        if (user == null) {
            if (path.startsWith("/api/")) {
                httpResponse.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                httpResponse.setContentType("application/json");
                objectMapper.writeValue(httpResponse.getWriter(), Map.of("message", "Please sign in."));
            } else {
                httpResponse.sendRedirect(httpRequest.getContextPath() + "/login.html");
            }
            return;
        }

        String method = httpRequest.getMethod();
        if (isManagementPath(path, method) && !"OWNER".equals(user.role())) {
            deny(httpResponse, HttpServletResponse.SC_FORBIDDEN, "Only the owner can manage accounts, categories, or budgets.");
            return;
        }
        if (path.startsWith("/api/entries") && !"GET".equals(method)) {
            if ("CONTRIBUTOR".equals(user.role()) && "DELETE".equals(method)) {
                deny(httpResponse, HttpServletResponse.SC_FORBIDDEN, "Contributors cannot delete entries.");
                return;
            }
            if ("VIEWER".equals(user.role())) {
                deny(httpResponse, HttpServletResponse.SC_FORBIDDEN, "This role has read-only access.");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private boolean isPublic(String path) {
        return "/login.html".equals(path)
                || "/login.js".equals(path)
                || "/login.css".equals(path)
                || "/api/auth/login".equals(path)
                || "/api/health".equals(path)
                || path.startsWith("/fonts/");
    }

    private boolean isManagementPath(String path, String method) {
        if ((path.equals("/api/accounts/manage") || path.equals("/api/categories/manage"))
                && "GET".equals(method)) {
            return true;
        }
        return (path.startsWith("/api/accounts")
                || path.startsWith("/api/categories")
                || path.startsWith("/api/budgets"))
                && !"GET".equals(method);
    }

    private void deny(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        objectMapper.writeValue(response.getWriter(), Map.of("message", message));
    }
}