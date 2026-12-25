
package com.krikbuzz.chat;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches/{matchId}/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping
    public List<ChatMessage> getMessages(
            @PathVariable String matchId) {

        return chatService.getRecentMessages(matchId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> sendMessage(
            @PathVariable String matchId,
            @RequestBody ChatRequest request,
            Authentication authentication) {

        if (authentication == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please login before sending a message");
        }

        ChatMessage savedMessage = chatService.sendMessage(
                authentication.getName(),
                matchId,
                request.text()
        );

        return Map.of(
                "message", "Chat message sent successfully",
                "id", savedMessage.getId(),
                "userName", savedMessage.getUserName(),
                "text", savedMessage.getMessage(),
                "createdAt", savedMessage.getCreatedAt().toString()
        );
    }

    public record ChatRequest(String text) {
    }
}
