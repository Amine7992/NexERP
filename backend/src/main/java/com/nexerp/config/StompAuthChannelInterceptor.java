package com.nexerp.config;

import com.nexerp.auth.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.security.Principal;

/**
 * STOMP runs over an already-open WebSocket, so it can't reuse the HTTP
 * Authorization-header filter (JwtAuthenticationFilter) - instead this
 * intercepts the CONNECT frame, reads its own "Authorization" STOMP
 * header, and validates it with the exact same JwtService every REST
 * request uses. The resulting Principal is attached to the STOMP session
 * and automatically carried on every later frame, which is what lets
 * convertAndSendToUser(email, ...) address this session's private queue
 * without a client ever being able to address another user's.
 *
 * A plain Principal (not the full Spring Security Authentication used on
 * the HTTP side) is used deliberately: Authentication.getName() is not
 * guaranteed to resolve to the username for every principal type, and
 * convertAndSendToUser's addressing depends entirely on getName() matching
 * the email passed by NotificationService - a bare Principal makes that
 * match explicit instead of relying on Spring Security's internal
 * unwrapping rules. No @MessageMapping handlers exist yet that would need
 * the full authority set on this session.
 */
@Component
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;

    public StompAuthChannelInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            String header = accessor.getFirstNativeHeader("Authorization");
            if (header == null || !header.startsWith(BEARER_PREFIX)) {
                throw new MessagingException("Missing bearer token on STOMP CONNECT");
            }
            try {
                JwtService.DecodedToken decoded = jwtService.parse(header.substring(BEARER_PREFIX.length()));
                accessor.setUser(new StompPrincipal(decoded.email()));
            } catch (JwtException | IllegalArgumentException e) {
                throw new MessagingException("Invalid bearer token on STOMP CONNECT", e);
            }
        }
        return message;
    }

    private record StompPrincipal(String name) implements Principal {
        @Override
        public String getName() {
            return name;
        }
    }
}
