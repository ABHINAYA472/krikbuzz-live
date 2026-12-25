
package com.krikbuzz.ai;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.match.Ball;
import com.krikbuzz.match.BallRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class AskMatchService {

    private final BallRepository ballRepository;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    @Value("${app.gemini.api-key}")
    private String apiKey;

    @Value("${app.gemini.model}")
    private String model;

    public AskMatchService(
            BallRepository ballRepository,
            ObjectMapper objectMapper) {

        this.ballRepository = ballRepository;
        this.objectMapper = objectMapper;

        this.restClient = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com")
                .build();
    }

    public String ask(String matchId, String question) {

        if (apiKey == null || apiKey.isBlank()) {
            return "AI service is currently unavailable.";
        }

        // Read actual match deliveries from PostgreSQL.
        List<Ball> allBalls =
                ballRepository.findByMatchIdOrderBySeqAsc(matchId);

        if (allBalls.isEmpty()) {
            return "There is no match data available yet.";
        }

        Ball lastBall = allBalls.get(allBalls.size() - 1);

        int currentCycle = lastBall.getMatchCycle();
        int currentInnings = lastBall.getInnings();

        List<Ball> currentCycleBalls =
                ballRepository.findByMatchIdAndMatchCycleOrderBySeqAsc(
                        matchId, currentCycle
                );

        Map<String, Object> firstInnings =
                calculateInnings(currentCycleBalls, 1);

        Map<String, Object> secondInnings =
                calculateInnings(currentCycleBalls, 2);

        Map<String, Object> matchFacts = new HashMap<>();

        matchFacts.put("match", "India vs Australia");
        matchFacts.put("matchCycle", currentCycle);
        matchFacts.put("currentInnings", currentInnings);
        matchFacts.put("currentBattingTeam",
                currentInnings == 1 ? "India" : "Australia");
        matchFacts.put("firstInnings", firstInnings);
        matchFacts.put("secondInnings", secondInnings);
        matchFacts.put("lastSequenceNumber", lastBall.getSeq());

        // Include recent deliveries as additional factual context.
        List<Map<String, Object>> recentBalls = new ArrayList<>();

        int start = Math.max(0, currentCycleBalls.size() - 12);

        for (int i = start; i < currentCycleBalls.size(); i++) {

            Ball ball = currentCycleBalls.get(i);

            Map<String, Object> delivery = new HashMap<>();

            delivery.put("innings", ball.getInnings());
            delivery.put("over", ball.getOverNumber());
            delivery.put("ball", ball.getBallInOver());
            delivery.put("runs", ball.getRuns());
            delivery.put("wicket", ball.isWicket());

            recentBalls.add(delivery);
        }

        matchFacts.put("recentDeliveries", recentBalls);

        String prompt =
                "You are Ask Krik, a cricket match assistant. "
                + "Answer the user's question using ONLY the match facts "
                + "provided below. "
                + "Never invent player names, statistics, events or results. "
                + "Do not assume information that is not present. "
                + "If the requested information is unavailable, clearly "
                + "say that the available match data does not contain it. "
                + "Keep the answer simple and concise.\n\n"
                + "MATCH FACTS:\n"
                + matchFacts
                + "\n\nUSER QUESTION:\n"
                + question;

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
                            "temperature", 0.2,
                            "maxOutputTokens", 200
                    )
            );

            JsonNode response = restClient.post()
                    .uri("/v1beta/models/" + model
                            + ":generateContent?key=" + apiKey)
                    .body(request)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null) {
                return "I couldn't generate an answer right now.";
            }

            JsonNode textNode = response
                    .path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text");

            if (textNode.isMissingNode() || textNode.isNull()) {
                return "I couldn't find an answer in the available match data.";
            }

            return textNode.asText().trim();

        } catch (Exception e) {

            System.err.println(
                    "Ask Krik error: " + e.getMessage()
            );

            return "Ask Krik is temporarily unavailable. Please try again.";
        }
    }

    private Map<String, Object> calculateInnings(
            List<Ball> balls, int inningsNumber) {

        int totalRuns = 0;
        int wickets = 0;
        int legalBalls = 0;

        for (Ball ball : balls) {

            if (ball.getInnings() == inningsNumber) {

                totalRuns += ball.getRuns();

                if (ball.isWicket()) {
                    wickets++;
                }

                if (ball.isLegalDelivery()) {
                    legalBalls++;
                }
            }
        }

        double runRate = 0;

        if (legalBalls > 0) {
            runRate = (totalRuns * 6.0) / legalBalls;
        }

        Map<String, Object> result = new HashMap<>();

        result.put("runs", totalRuns);
        result.put("wickets", wickets);
        result.put("overs",
                (legalBalls / 6) + "." + (legalBalls % 6));
        result.put("runRate",
                Math.round(runRate * 100.0) / 100.0);
        result.put("totalBalls", legalBalls);

        return result;
    }
}
