
package com.krikbuzz.ai;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class GeminiCommentaryService {

    @Value("${app.gemini.api-key}")
    private String apiKey;

    @Value("${app.gemini.model}")
    private String model;

    private final RestClient restClient;

    public GeminiCommentaryService() {
        this.restClient = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .build();
    }

    public String generateCommentary(
            String team,
            int runs,
            boolean wicket,
            int innings,
            int overNumber,
            int ballInOver) {

        if (apiKey == null || apiKey.isBlank()) {
            return "Live delivery recorded.";
        }

        String prompt = "You are a professional cricket commentator. "
                + "Write exactly one short, exciting commentary sentence "
                + "using only these delivery facts. Do not invent player "
                + "names or match statistics. Team: " + team
                + ", runs scored: " + runs
                + ", wicket: " + wicket
                + ", innings: " + innings
                + ", over: " + overNumber
                + ", ball: " + ballInOver + ".";

        try {
            Map<String, Object> request = Map.of(
                    "contents", new Object[]{
                            Map.of(
                                    "parts", new Object[]{
                                            Map.of("text", prompt)
                                    }
                            )
                    },
                    "generationConfig", Map.of(
                            "temperature", 0.4,
                            "maxOutputTokens", 80
                    )
            );

            Map response = restClient.post()
                    .uri("/v1beta/models/" + model
                            + ":generateContent?key=" + apiKey)
                    .body(request)
                    .retrieve()
                    .body(Map.class);

            if (response == null) {
                return "Live delivery recorded.";
            }

            var candidates = (java.util.List<Map<String, Object>>)
                    response.get("candidates");

            if (candidates == null || candidates.isEmpty()) {
                return "Live delivery recorded.";
            }

            var content = (Map<String, Object>)
                    candidates.get(0).get("content");

            var parts = (java.util.List<Map<String, Object>>)
                    content.get("parts");

            if (parts == null || parts.isEmpty()) {
                return "Live delivery recorded.";
            }

            return String.valueOf(parts.get(0).get("text")).trim();

        } catch (Exception exception) {
            System.err.println(
                    "Gemini commentary error: " + exception.getMessage()
            );
            return "Live delivery recorded.";
        }
    }
}
