package com.example.enterprise.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class CacheControlFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        String path = request.getRequestURI();
        String method = request.getMethod();

        if (path.startsWith("/api/auth/")) {
            response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
            response.setHeader("Pragma", "no-cache");
        } else if ("GET".equalsIgnoreCase(method)
                && (path.startsWith("/api/products") || path.startsWith("/api/v1/products")
                    || path.startsWith("/api/audit-logs") || path.startsWith("/api/v1/audit-logs"))) {
            response.setHeader("Cache-Control", "public, max-age=60, must-revalidate");
            response.setHeader("Vary", "Authorization, Accept-Encoding");
        } else {
            response.setHeader("Cache-Control", "no-store");
        }

        filterChain.doFilter(request, response);
    }
}
