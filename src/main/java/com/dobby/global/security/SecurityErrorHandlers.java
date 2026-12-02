package com.dobby.global.security;

import com.dobby.global.exception.ErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * 토큰이 없거나(401) 권한이 없을 때(403)도 GlobalExceptionHandler 와 같은 JSON 형식으로 응답.
 * (기본값은 본문 없는 403 이라 프론트에서 원인 구분이 어려움)
 */
public final class SecurityErrorHandlers {

    private SecurityErrorHandlers() {}

    public static AuthenticationEntryPoint unauthorized() {
        return (request, response, ex) -> write(response, ErrorCode.UNAUTHORIZED);
    }

    public static AccessDeniedHandler forbidden() {
        return (request, response, ex) -> write(response, ErrorCode.FORBIDDEN);
    }

    private static void write(HttpServletResponse response, ErrorCode ec) throws IOException {
        response.setStatus(ec.getStatus().value());
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(String.format(
                "{\"code\":\"%s\",\"message\":\"%s\",\"timestamp\":\"%s\"}",
                ec.getCode(), ec.getMessage(), LocalDateTime.now()));
    }
}
