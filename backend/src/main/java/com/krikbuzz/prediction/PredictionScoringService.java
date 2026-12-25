
package com.krikbuzz.prediction;

import com.krikbuzz.match.Ball;
import com.krikbuzz.match.BallRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PredictionScoringService {

    private final PredictionRepository predictionRepository;
    private final BallRepository ballRepository;

    public PredictionScoringService(
            PredictionRepository predictionRepository,
            BallRepository ballRepository) {

        this.predictionRepository = predictionRepository;
        this.ballRepository = ballRepository;
    }

    @Transactional
    public void scoreCompletedOver(
            String matchId,
            int cycle,
            int innings,
            int overNumber) {

        scoreOver(matchId, cycle, innings, overNumber);
    }

    @Transactional
    public void scoreInningsEnd(
            String matchId,
            int cycle,
            int innings) {

        List<Ball> balls =
                ballRepository.findByMatchIdAndMatchCycleOrderBySeqAsc(
                        matchId, cycle
                );

        int lastOver = 0;
        int ballsInLastOver = 0;

        for (Ball ball : balls) {
            if (ball.getInnings() == innings) {
                if (ball.getOverNumber() > lastOver) {
                    lastOver = ball.getOverNumber();
                    ballsInLastOver = 1;
                } else if (ball.getOverNumber() == lastOver) {
                    ballsInLastOver++;
                }
            }
        }

        // Score an unfinished over when the innings ends.
        if (lastOver > 0 && ballsInLastOver < 6) {
            scoreOver(matchId, cycle, innings, lastOver);
        }
    }

    private void scoreOver(
            String matchId,
            int cycle,
            int innings,
            int overNumber) {

        List<Ball> balls =
                ballRepository.findByMatchIdAndMatchCycleOrderBySeqAsc(
                        matchId, cycle
                );

        int actualRuns = 0;

        for (Ball ball : balls) {
            if (ball.getInnings() == innings
                    && ball.getOverNumber() == overNumber) {
                actualRuns += ball.getRuns();
            }
        }

        String actualBucket;

        if (actualRuns <= 5) {
            actualBucket = "0-5";
        } else if (actualRuns <= 10) {
            actualBucket = "6-10";
        } else {
            actualBucket = "11+";
        }

        List<Prediction> predictions =
                predictionRepository
                        .findByMatchIdAndMatchCycleAndInningsAndOverNumber(
                                matchId,
                                cycle,
                                innings,
                                overNumber
                        );

        int actualIndex = getBucketIndex(actualBucket);

        for (Prediction prediction : predictions) {

            int predictedIndex =
                    getBucketIndex(prediction.getBucket());

            int difference =
                    Math.abs(actualIndex - predictedIndex);

            int points = 0;

            if (difference == 0) {
                points = 10;
            } else if (difference == 1) {
                points = 3;
            }

            prediction.setPoints(points);
        }

        predictionRepository.saveAll(predictions);

        System.out.println(
                "Scored cycle " + cycle
                        + " | innings " + innings
                        + " | over " + overNumber
                        + " | actual runs: " + actualRuns
                        + " | bucket: " + actualBucket
        );
    }

    private int getBucketIndex(String bucket) {
        if ("0-5".equals(bucket)) {
            return 0;
        }

        if ("6-10".equals(bucket)) {
            return 1;
        }

        return 2;
    }
}
