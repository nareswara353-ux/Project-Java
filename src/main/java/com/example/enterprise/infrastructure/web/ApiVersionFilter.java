package com.example.enterprise.infrastructure.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class ApiVersionFilter extends OncePerRequestFilter {

    private static final String SUNSET_DATE = "Wed, 31 Dec 2026 23:59:59 GMT";

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        String uri = request.getRequestURI();

        if (uri.startsWith("/api/v1/")) {
            response.setHeader("X-API-Version", "v1");
            response.setHeader("X-Deprecated", "false");
        } else if (uri.startsWith("/api/")
                && !uri.startsWith("/api/auth/")
                && !uri.startsWith("/api/health")
                && !uri.startsWith("/api/actuator/")
                && !uri.startsWith("/api/h2-console/")
                && !uri.startsWith("/api/v3/")
                && !uri.startsWith("/api/swagger-ui/")) {

            response.setHeader("X-API-Version", "legacy");
            response.setHeader("X-Deprecated", "true");
            response.setHeader("Deprecation", "true");
            response.setHeader("Sunset", SUNSET_DATE);
            String successor = "/api/v1" + uri.substring("/api".length());
            response.setHeader("Link", "<" + successor + ">; rel=\"successor-version\"");
        }

        filterChain.doFilter(request, response);
    }
}
