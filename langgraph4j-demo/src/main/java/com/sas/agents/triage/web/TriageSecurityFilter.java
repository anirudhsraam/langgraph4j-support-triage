package com.sas.agents.triage.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TriageSecurityFilter extends HttpFilter {
    private final String requiredApiKey;
    private final int rateLimitPerMinute;
    private final Map<String, Deque<Long>> requestsByClient = new ConcurrentHashMap<>();

    public TriageSecurityFilter(
            @Value("${service.api-key:}") String requiredApiKey,
            @Value("${service.rate-limit-per-minute:60}") int rateLimitPerMinute) {
        this.requiredApiKey = requiredApiKey == null ? "" : requiredApiKey.trim();
        this.rateLimitPerMinute = Math.max(1, rateLimitPerMinute);
    }

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response,
                           FilterChain chain) throws IOException, ServletException {
        if (!requiredApiKey.isBlank()
                && !requiredApiKey.equals(request.getHeader("X-API-Key"))) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "A valid X-API-Key header is required");
            return;
        }

        String client = request.getRemoteAddr();
        long now = System.currentTimeMillis();
        Deque<Long> timestamps = requestsByClient.computeIfAbsent(client, ignored -> new ArrayDeque<>());
        synchronized (timestamps) {
            timestamps.removeIf(timestamp -> timestamp < now - 60_000);
            if (timestamps.size() >= rateLimitPerMinute) {
                writeError(response, 429, "Rate limit exceeded");
                return;
            }
            timestamps.addLast(now);
        }
        chain.doFilter(request, response);
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"" + message.replace("\"", "\\\"") + "\"}");
    }
}
