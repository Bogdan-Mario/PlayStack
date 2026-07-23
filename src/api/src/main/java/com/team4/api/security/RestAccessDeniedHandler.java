package com.team4.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team4.api.common.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Returneaza 403 cu corp JSON {@link ApiError} cand un utilizator autentificat
 * nu are rolul necesar pentru un endpoint (in loc de pagina/redirect implicita).
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public RestAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiError error = ApiError.of("FORBIDDEN", "You do not have permission to perform this action.");
        objectMapper.writeValue(response.getOutputStream(), error);
    }
}
