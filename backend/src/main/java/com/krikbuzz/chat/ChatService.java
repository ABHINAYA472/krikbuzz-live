
package com.krikbuzz.chat;

import com.krikbuzz.auth.User;
import com.krikbuzz.auth.UserRepository;
import com.krikbuzz.websocket.MatchWebSocketHandler;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChatService {

    private final ChatRepository chatRepository;
    private final UserRepository userRepository;
    private final ChatModerationService moderationService;
    private final MatchWebSocketHandler webSocketHandler;

    private final ConcurrentHashMap<Long, Deque<Long>> messageTimes =
            new ConcurrentHashMap<>();

    public ChatService(
            ChatRepository chatRepository,
            UserRepository userRepository,
            ChatModerationService moderationService,
            MatchWebSocketHandler webSocketHandler) {

        this.chatRepository = chatRepository;
        this.userRepository = userRepository;
        this.moderationService = moderationService;
        this.webSocketHandler = webSocketHandler;
    }

    @Transactional
    public ChatMessage sendMessage(
            String email,
            String matchId,
            String message) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "User not found"));

        if (matchId == null || matchId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid match ID");
        }

        if (message == null || message.isBlank()
                || message.trim().length() > 500) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Message must contain 1 to 500 characters");
        }

        checkRateLimit(user.getId());

        String cleanMessage = message.trim();

        boolean safe = moderationService.isSafe(cleanMessage);

        if (!safe) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "Message blocked by AI moderation");
        }

        ChatMessage chatMessage = new ChatMessage(
                matchId,
                user.getId(),
                user.getName(),
                cleanMessage
        );

        ChatMessage savedMessage =
                chatRepository.save(chatMessage);

        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {

            @Override
            public void afterCommit() {
                webSocketHandler.broadcastChatMessage(savedMessage);
            }
        });

        return savedMessage;
    }

    public List<ChatMessage> getRecentMessages(String matchId) {

        List<ChatMessage> messages =
                chatRepository.findTop100ByMatchIdOrderByCreatedAtDesc(
                        matchId);

        Collections.reverse(messages);

        return messages;
    }

    private void checkRateLimit(Long userId) {

        long now = System.currentTimeMillis();
        long windowStart = now - 10_000;

        Deque<Long> times = messageTimes.computeIfAbsent(
                userId,
                key -> new ArrayDeque<>());

        synchronized (times) {

            while (!times.isEmpty()
                    && times.peekFirst() <= windowStart) {

                times.removeFirst();
            }

            if (times.size() >= 5) {

                throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Maximum 5 messages allowed in 10 seconds");
            }

            times.addLast(now);
        }
    }
}
