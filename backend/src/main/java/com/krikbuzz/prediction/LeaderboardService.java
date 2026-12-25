
package com.krikbuzz.prediction;

import com.krikbuzz.auth.User;
import com.krikbuzz.auth.UserRepository;

import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class LeaderboardService {

    private final PredictionRepository predictionRepository;
    private final UserRepository userRepository;

    public LeaderboardService(
            PredictionRepository predictionRepository,
            UserRepository userRepository) {

        this.predictionRepository = predictionRepository;
        this.userRepository = userRepository;
    }

    public List<Map<String, Object>> getLeaderboard(
            String matchId,
            int cycle) {

        List<Prediction> predictions =
                predictionRepository.findByMatchIdAndMatchCycle(
                        matchId, cycle
                );

        Map<Long, Integer> scores = new HashMap<>();

        for (Prediction prediction : predictions) {

            int points = prediction.getPoints() == null
                    ? 0
                    : prediction.getPoints();

            scores.merge(
                    prediction.getUserId(),
                    points,
                    Integer::sum
            );
        }

        List<Map<String, Object>> leaderboard =
                new ArrayList<>();

        for (Map.Entry<Long, Integer> entry : scores.entrySet()) {

            User user = userRepository.findById(entry.getKey())
                    .orElse(null);

            if (user == null) {
                continue;
            }

            Map<String, Object> row = new HashMap<>();

            row.put("userId", user.getId());
            row.put("name", user.getName());
            row.put("points", entry.getValue());

            leaderboard.add(row);
        }

        leaderboard.sort((a, b) ->
                Integer.compare(
                        (Integer) b.get("points"),
                        (Integer) a.get("points")
                )
        );

        for (int i = 0; i < leaderboard.size(); i++) {
            leaderboard.get(i).put("rank", i + 1);
        }

        return leaderboard;
    }
}
