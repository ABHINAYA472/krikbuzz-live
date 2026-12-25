
package com.krikbuzz.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.krikbuzz.match.Ball;
import com.krikbuzz.match.BallRepository;
import com.krikbuzz.chat.ChatMessage;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.net.URI;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private final BallRepository ballRepository;
    private final ObjectMapper objectMapper;

    private final ConcurrentHashMap<String, Set<WebSocketSession>> sessions =
            new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, Long> lastSentSeq =
            new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, Object> sessionLocks =
            new ConcurrentHashMap<>();

    public MatchWebSocketHandler(
            BallRepository ballRepository,
            ObjectMapper objectMapper) {

        this.ballRepository = ballRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session)
            throws Exception {

        URI uri = session.getUri();

        String matchId = getParameter(uri, "matchId");
        String sinceValue = getParameter(uri, "since");

        if (matchId == null || matchId.isBlank()) {
            session.close(CloseStatus.BAD_DATA);
            return;
        }

        long since = 0;

        if (sinceValue != null) {
            try {
                since = Long.parseLong(sinceValue);

                if (since < 0) {
                    session.close(CloseStatus.BAD_DATA);
                    return;
                }

            } catch (NumberFormatException e) {
                session.close(CloseStatus.BAD_DATA);
                return;
            }
        }

        String sessionId = session.getId();

        sessionLocks.put(sessionId, new Object());
        lastSentSeq.put(sessionId, since);

        sessions.computeIfAbsent(
                matchId,
                key -> ConcurrentHashMap.newKeySet()
        ).add(session);

        Object lock = sessionLocks.get(sessionId);

        synchronized (lock) {

            for (Ball ball : ballRepository
                    .findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                            matchId, since)) {

                sendBall(session, ball);
            }
        }

        System.out.println(
                "WebSocket connected: " + matchId
                        + " | Reconnected after seq: " + since
        );
    }

    public void broadcast(Ball ball) {

        Set<WebSocketSession> matchSessions =
                sessions.get(ball.getMatchId());

        if (matchSessions == null) {
            return;
        }

        for (WebSocketSession session : matchSessions) {

            String sessionId = session.getId();
            Object lock = sessionLocks.get(sessionId);

            if (lock == null) {
                continue;
            }

            synchronized (lock) {

                try {
                    sendBall(session, ball);

                } catch (Exception e) {
                    System.out.println(
                            "Could not send ball: " + e.getMessage()
                    );
                }
            }
        }
    }

    public void broadcastCommentary(
            String matchId,
            long seq,
            String commentary) {

        ObjectNode message = objectMapper.createObjectNode();

        message.put("type", "commentary");
        message.put("seq", seq);
        message.put("commentary", commentary);

        broadcastJson(matchId, message);
    }

    // Broadcast a newly saved chat message to all fans.
    public void broadcastChatMessage(ChatMessage chatMessage) {

        ObjectNode message = objectMapper.createObjectNode();

        message.put("type", "chat");
        message.put("id", chatMessage.getId());
        message.put("matchId", chatMessage.getMatchId());
        message.put("userId", chatMessage.getUserId());
        message.put("userName", chatMessage.getUserName());
        message.put("message", chatMessage.getMessage());
        message.put(
                "createdAt",
                chatMessage.getCreatedAt().toString()
        );

        broadcastJson(chatMessage.getMatchId(), message);
    }

    private void broadcastJson(String matchId, ObjectNode message) {

        Set<WebSocketSession> matchSessions = sessions.get(matchId);

        if (matchSessions == null) {
            return;
        }

        String json;

        try {
            json = objectMapper.writeValueAsString(message);
        } catch (Exception e) {
            System.out.println("Could not create WebSocket message.");
            return;
        }

        for (WebSocketSession session : matchSessions) {

            Object lock = sessionLocks.get(session.getId());

            if (lock == null) {
                continue;
            }

            synchronized (lock) {

                try {
                    if (session.isOpen()) {
                        session.sendMessage(new TextMessage(json));
                    }
                } catch (Exception e) {
                    System.out.println(
                            "Could not send WebSocket message: "
                                    + e.getMessage()
                    );
                }
            }
        }
    }

    private void sendBall(WebSocketSession session, Ball ball)
            throws Exception {

        if (!session.isOpen()) {
            return;
        }

        String sessionId = session.getId();

        long previousSeq = lastSentSeq.getOrDefault(sessionId, 0L);

        if (ball.getSeq() <= previousSeq) {
            return;
        }

        ObjectNode message = objectMapper.valueToTree(ball);
        message.put("type", "ball");

        String json = objectMapper.writeValueAsString(message);

        session.sendMessage(new TextMessage(json));

        lastSentSeq.put(sessionId, ball.getSeq());
    }

    private String getParameter(URI uri, String parameter) {

        if (uri == null || uri.getQuery() == null) {
            return null;
        }

        for (String pair : uri.getQuery().split("&")) {

            String[] parts = pair.split("=", 2);

            if (parts.length == 2 && parts[0].equals(parameter)) {
                return parts[1];
            }
        }

        return null;
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status) {

        String sessionId = session.getId();

        sessions.values().forEach(set -> set.remove(session));

        lastSentSeq.remove(sessionId);
        sessionLocks.remove(sessionId);

        System.out.println("WebSocket disconnected");
    }
}
