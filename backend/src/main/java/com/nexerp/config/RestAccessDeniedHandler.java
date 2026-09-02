package com.nexerp.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nexerp.audit.domain.SecurityEventResult;
import com.nexerp.audit.domain.SecurityEventType;
import com.nexerp.audit.service.SecurityEventService;
import com.nexerp.common.exception.ErrorResponse;
import com.nexerp.common.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final SecurityEventService securityEventService;

    public RestAccessDeniedHandler(ObjectMapper objectMapper, SecurityEventService securityEventService) {
        this.objectMapper = objectMapper;
        this.securityEventService = securityEventService;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException)
            throws IOException {
        securityEventService.record(CurrentUser.id().orElse(null), SecurityEventType.ACCESS_DENIED,
                SecurityEventResult.FAILURE, request.getRemoteAddr(), request.getHeader("User-Agent"),
                request.getMethod() + " " + request.getRequestURI());

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ErrorResponse body = ErrorResponse.of(403, "ACCESS_DENIED",
                "You do not have permission to perform this action", List.of());
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
