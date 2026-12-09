package com.msa.common.auth;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.springframework.http.MediaType;

import com.msa.common.core.error.CommonErrorCode;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 필터 단계에서는 GlobalExceptionHandler 가 동작하지 않으므로 같은 ApiResponse 형식으로 직접 쓴다.
 */
public final class AuthErrorResponses {

    private AuthErrorResponses() {
    }

    public static void write(HttpServletResponse response, CommonErrorCode error, Instant now) throws IOException {
        response.setStatus(error.status().value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"status\":" + error.status().value()
                + ",\"code\":\"" + error.code()
                + "\",\"message\":\"" + error.message()
                + "\",\"data\":null,\"errors\":null,\"timestamp\":\"" + now + "\"}");
    }
}
