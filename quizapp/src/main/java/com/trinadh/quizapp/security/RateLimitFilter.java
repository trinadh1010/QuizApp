package com.trinadh.quizapp.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A small in-memory limiter per client address for the public endpoints (sign-up and login), to slow down
 * bots and password guessing. It resets when the server restarts. Behind a reverse proxy, make sure the
 * proxy passes the real client address (server.forward-headers-strategy), otherwise all users share one limit.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private final int registerPerHour;
    private final int loginPerFiveMinutes;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    public RateLimitFilter(int registerPerHour, int loginPerFiveMinutes) {
        this.registerPerHour = registerPerHour;
        this.loginPerFiveMinutes = loginPerFiveMinutes;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if ("POST".equals(request.getMethod())) {
            if (path.startsWith("/Auth/register") && registerPerHour > 0) {
                if (!allow("register:" + request.getRemoteAddr(), registerPerHour, 3_600_000L)) {
                    tooMany(response);
                    return;
                }
            } else if (path.equals("/Auth/login") && loginPerFiveMinutes > 0) {
                if (!allow("login:" + request.getRemoteAddr(), loginPerFiveMinutes, 300_000L)) {
                    tooMany(response);
                    return;
                }
            }
        }
        chain.doFilter(request, response);
    }

    private boolean allow(String key, int max, long windowMs) {
        long now = System.currentTimeMillis();
        if (hits.size() > 50_000) {
            hits.clear();   // protection against memory growth
        }
        Deque<Long> times = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && now - times.peekFirst() > windowMs) {
                times.pollFirst();
            }
            if (times.size() >= max) {
                return false;
            }
            times.addLast(now);
            return true;
        }
    }

    private void tooMany(HttpServletResponse response) throws IOException {
        response.setStatus(429);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"message\":\"Too many attempts. Please wait a while and try again.\",\"code\":\"TOO_MANY_REQUESTS\"}");
    }
}
