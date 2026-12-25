
package com.krikbuzz.match;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.krikbuzz.ai.AskMatchService;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final BallRepository ballRepository;
    private final AskMatchService askMatchService;
    private final BallSimulatorService ballSimulatorService;

    public MatchController(
            BallRepository ballRepository,
            AskMatchService askMatchService,
            BallSimulatorService ballSimulatorService) {

        this.ballRepository = ballRepository;
        this.askMatchService = askMatchService;
        this.ballSimulatorService = ballSimulatorService;
    }

    @GetMapping
    public List<Map<String, Object>> matches() {

        return List.of(Map.of(
            "id", "demo",
            "team1", "India",
            "team2", "Australia",
            "status", "LIVE",
            "venue", "Krikbuzz Demo Stadium",
            "format", "T20"
        ));
    }

    @GetMapping("/{id}/balls")
    public Map<String, Object> getBalls(
            @PathVariable String id,
            @RequestParam(defaultValue = "0") long since) {

        List<Ball> balls =
                ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
                        id, since
                );

        return Map.of("balls", balls);
    }

    @GetMapping("/{id}/score")
    public Map<String, Object> getScore(@PathVariable String id) {

        List<Ball> allBalls =
                ballRepository.findByMatchIdOrderBySeqAsc(id);

        int currentCycle = 1;
        int currentInnings = 1;
        long lastSeq = 0;

        if (!allBalls.isEmpty()) {

            Ball lastBall = allBalls.get(allBalls.size() - 1);

            currentCycle = lastBall.getMatchCycle();
            currentInnings = lastBall.getInnings();
            lastSeq = lastBall.getSeq();
        }

        List<Ball> currentCycleBalls =
                ballRepository.findByMatchIdAndMatchCycleOrderBySeqAsc(
                        id, currentCycle
                );

        Map<String, Object> firstInnings =
                calculateInnings(currentCycleBalls, 1);

        Map<String, Object> secondInnings =
                calculateInnings(currentCycleBalls, 2);

        Map<String, Object> currentScore =
                currentInnings == 1 ? firstInnings : secondInnings;

        Map<String, Object> score = new HashMap<>();

        score.put("matchId", id);
        score.put("matchCycle", currentCycle);
        score.put("lastSeq", lastSeq);
        score.put("innings", currentInnings);

        score.put("team",
                currentInnings == 1 ? "India" : "Australia");

        score.put("runs", currentScore.get("runs"));
        score.put("wickets", currentScore.get("wickets"));
        score.put("overs", currentScore.get("overs"));
        score.put("runRate", currentScore.get("runRate"));
        score.put("totalBalls", currentScore.get("totalBalls"));

        score.put("firstInnings", firstInnings);
        score.put("secondInnings", secondInnings);

        return score;
    }

    // Admin-only manual ball simulation
    @PostMapping("/{id}/simulate")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> simulate(@PathVariable String id) {

        if (!"demo".equals(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Match not found"
            );
        }

        ballSimulatorService.generateBallNow();

        return Map.of(
                "message",
                "Ball generated successfully"
        );
    }

    // Ask Krik AI match assistant
    @PostMapping("/{id}/ask")
    public Map<String, String> askMatch(
            @PathVariable String id,
            @RequestBody Map<String, String> request) {

        String question = request.get("question");

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException(
                    "Question cannot be empty"
            );
        }

        if (question.length() > 500) {
            throw new IllegalArgumentException(
                    "Question must not exceed 500 characters"
            );
        }

        String answer = askMatchService.ask(id, question.trim());

        return Map.of("answer", answer);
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

        int overs = legalBalls / 6;
        int remainingBalls = legalBalls % 6;

        double runRate = 0;

        if (legalBalls > 0) {
            runRate = (totalRuns * 6.0) / legalBalls;
        }

        Map<String, Object> result = new HashMap<>();

        result.put("runs", totalRuns);
        result.put("wickets", wickets);
        result.put("overs", overs + "." + remainingBalls);
        result.put("runRate",
                Math.round(runRate * 100.0) / 100.0);
        result.put("totalBalls", legalBalls);

        return result;
    }
}
