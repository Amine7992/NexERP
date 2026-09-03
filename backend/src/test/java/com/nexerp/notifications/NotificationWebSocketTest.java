package com.nexerp.notifications;

import com.nexerp.auth.security.JwtService;
import com.nexerp.notifications.domain.NotificationType;
import com.nexerp.notifications.service.NotificationService;
import com.nexerp.notifications.web.NotificationResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.nexerp.users.domain.User;
import com.nexerp.users.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Connects to the real STOMP endpoint over an actual WebSocket (a genuine
 * client-server round trip on a random local port, not a mocked message
 * bus) and proves two things: a valid bearer token on CONNECT authenticates
 * the session, and NotificationService.notify() pushes live to that user's
 * private queue - the whole point of wiring WebSocket in at all.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Transactional
class NotificationWebSocketTest {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JwtService jwtService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private NotificationService notificationService;

    private UUID userId;
    private String accessToken;

    @BeforeEach
    void seed() {
        User user = userRepository.save(new User("ws-" + UUID.randomUUID() + "@example.com", "hash", "WS", "User"));
        userId = user.getId();
        accessToken = jwtService.generateAccessToken(userId, user.getEmail(), Set.of());
    }

    private WebSocketStompClient client() {
        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        // The server's own ObjectMapper gets JavaTimeModule from Spring Boot's Jackson
        // autoconfiguration; this test client builds its converter by hand, so it needs
        // the same module registered explicitly to deserialize the Instant fields.
        converter.setObjectMapper(new ObjectMapper().registerModule(new JavaTimeModule()));
        stompClient.setMessageConverter(converter);
        return stompClient;
    }

    @Test
    void connectingWithoutAValidToken_isRejected() {
        WebSocketStompClient stompClient = client();
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer not-a-real-token");

        CompletableFuture<StompSession> connected = stompClient.connectAsync(
                "ws://localhost:" + port + "/ws/websocket", (WebSocketHttpHeaders) null, connectHeaders,
                new StompSessionHandlerAdapter() {
                });

        assertThatThrownBy(() -> connected.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void notify_pushesLiveToTheUsersPrivateQueue() throws Exception {
        WebSocketStompClient stompClient = client();
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + accessToken);

        CompletableFuture<NotificationResponse> received = new CompletableFuture<>();
        StompSession session = stompClient
                .connectAsync("ws://localhost:" + port + "/ws/websocket", (WebSocketHttpHeaders) null, connectHeaders,
                        new StompSessionHandlerAdapter() {
                            @Override
                            public void handleException(StompSession s, StompCommand command, StompHeaders headers,
                                                         byte[] payload, Throwable exception) {
                                received.completeExceptionally(exception);
                            }

                            @Override
                            public void handleTransportError(StompSession s, Throwable exception) {
                                received.completeExceptionally(exception);
                            }
                        })
                .get(5, TimeUnit.SECONDS);

        session.subscribe("/user/queue/notifications", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return NotificationResponse.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                if (payload instanceof NotificationResponse response) {
                    received.complete(response);
                } else {
                    received.completeExceptionally(new IllegalStateException("Unexpected payload: " + payload));
                }
            }
        });
        // Give the broker a moment to register the subscription before we publish.
        Thread.sleep(1500);

        notificationService.notify(userId, NotificationType.EXPENSE_APPROVED, "Expense approved",
                "Your expense EXP-2026-000001 was approved.", "/finance/expenses/1");

        NotificationResponse message = received.get(10, TimeUnit.SECONDS);
        assertThat(message.title()).isEqualTo("Expense approved");
        assertThat(message.type()).isEqualTo(NotificationType.EXPENSE_APPROVED);
        assertThat(message.read()).isFalse();

        session.disconnect();
    }
}
