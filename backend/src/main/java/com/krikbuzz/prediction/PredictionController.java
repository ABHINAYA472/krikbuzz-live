
package com.krikbuzz.prediction;

import com.krikbuzz.match.Ball;
import com.krikbuzz.match.BallRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches/{matchId}")
public class PredictionController {

    private final PredictionService predictionService;
    private final LeaderboardService leaderboardService;
    private final BallRepository ballRepository;

    public PredictionController(
            PredictionService predictionService,
            LeaderboardService leaderboardService,
            BallRepository ballRepository) {

        this.predictionService = predictionService;
        this.leaderboardService = leaderboardService;
        this.ballRepository = ballRepository;
    }

    @PostMapping("/predictions")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> submitPrediction(
            @PathVariable String matchId,
            @RequestBody PredictionRequest request,
            Authentication authentication) {

        Prediction prediction = predictionService.submitPrediction(
                authentication.getName(),
                matchId,
                request.innings(),
                request.over(),
                request.bucket()
        );

        return Map.of(
                "message", "Prediction submitted successfully",
                "predictionId", prediction.getId(),
                "innings", prediction.getInnings(),
                "over", prediction.getOverNumber(),
                "bucket", prediction.getBucket()
        );
    }

    @GetMapping("/leaderboard")
    public List<Map<String, Object>> getLeaderboard(
            @PathVariable String matchId) {

        Ball latestBall = ballRepository
                .findTopByMatchIdOrderBySeqDesc(matchId)
                .orElse(null);

        if (latestBall == null) {
            return List.of();
        }

        return leaderboardService.getLeaderboard(
                matchId,
                latestBall.getMatchCycle()
        );
    }

    public record PredictionRequest(
            int innings,
            int over,
            String bucket
    ) {
    }
}
