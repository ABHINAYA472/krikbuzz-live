
package com.krikbuzz.prediction;

import com.krikbuzz.auth.User;
import com.krikbuzz.auth.UserRepository;
import com.krikbuzz.match.Ball;
import com.krikbuzz.match.BallRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PredictionService {

    private final PredictionRepository predictionRepository;
    private final UserRepository userRepository;
    private final BallRepository ballRepository;

    public PredictionService(
            PredictionRepository predictionRepository,
            UserRepository userRepository,
            BallRepository ballRepository) {

        this.predictionRepository = predictionRepository;
        this.userRepository = userRepository;
        this.ballRepository = ballRepository;
    }

    @Transactional
    public Prediction submitPrediction(
            String email,
            String matchId,
            int innings,
            int overNumber,
            String bucket) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new AccessDeniedException("User not found"));

        if (innings < 1 || innings > 2
                || overNumber < 1 || overNumber > 20) {

            throw new IllegalArgumentException(
                    "Invalid innings or over number");
        }

        if (!List.of("0-5", "6-10", "11+").contains(bucket)) {
            throw new IllegalArgumentException(
                    "Invalid prediction bucket");
        }

        Ball latestBall = ballRepository
                .findTopByMatchIdOrderBySeqDesc(matchId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Match has not started yet"));

        int cycle = latestBall.getMatchCycle();
        int currentInnings = latestBall.getInnings();

        List<Ball> cycleBalls =
                ballRepository.findByMatchIdAndMatchCycleOrderBySeqAsc(
                        matchId, cycle);

        int legalBalls = 0;
        int wickets = 0;

        for (Ball ball : cycleBalls) {

            if (ball.getInnings() == currentInnings) {

                if (ball.isLegalDelivery()) {
                    legalBalls++;
                }

                if (ball.isWicket()) {
                    wickets++;
                }
            }
        }

        boolean inningsCompleted =
                wickets >= 10 || legalBalls >= 120;

        int targetInnings;
        int targetOver;

        if (innings == currentInnings && !inningsCompleted) {

            targetInnings = currentInnings;
            targetOver = latestBall.getOverNumber() + 1;

        } else if (currentInnings == 1
                && innings == 2
                && inningsCompleted) {

            targetInnings = 2;
            targetOver = 1;

        } else {

            throw new IllegalArgumentException(
                    "Predictions are allowed only for the next over");
        }

        if (overNumber != targetOver || targetOver > 20) {

            throw new IllegalArgumentException(
                    "Predictions are allowed only for the next over");
        }

        boolean alreadyPredicted = predictionRepository
                .findByUserIdAndMatchIdAndMatchCycleAndInningsAndOverNumber(
                        user.getId(),
                        matchId,
                        cycle,
                        targetInnings,
                        targetOver
                )
                .isPresent();

        if (alreadyPredicted) {

            throw new IllegalArgumentException(
                    "You have already predicted for this over");
        }

        Prediction prediction = new Prediction();

        prediction.setUserId(user.getId());
        prediction.setMatchId(matchId);
        prediction.setMatchCycle(cycle);
        prediction.setInnings(targetInnings);
        prediction.setOverNumber(targetOver);
        prediction.setBucket(bucket);

        return predictionRepository.save(prediction);
    }
}

