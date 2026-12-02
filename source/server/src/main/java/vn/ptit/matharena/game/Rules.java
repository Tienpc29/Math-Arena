package vn.ptit.matharena.game;

import java.util.Map;

public final class Rules {
    public static final long SECOND = 1_000_000_000L;
    public static final long SPEED_TIE_NS = 50_000_000L;
    public static final long CLASSIC_NS = 20 * SECOND;
    public static final long SPEED_NS = 120 * SECOND;
    public static final long QUESTION_NS = 15 * SECOND;
    public static final long PENALTY_NS = 3 * SECOND;
    public static final long RECONNECT_NS = 15 * SECOND;
    public static final long REVEAL_NS = 2_500_000_000L;

    private Rules() {
    }

    public static int[] classic(boolean a, boolean b, long elapsedA, long elapsedB) {
        int[] score = { a ? 10 : 0, b ? 10 : 0 };
        if (a && b && Math.abs(elapsedA - elapsedB) > SPEED_TIE_NS)
            score[elapsedA < elapsedB ? 0 : 1] += 5;
        return score;
    }

    public static int eloDelta(int a, int b, double resultA) {
        double expected = 1.0 / (1 + Math.pow(10, (b - a) / 400.0));
        return (int) Math.round(24 * (resultA - expected));
    }

    public static int searchRange(long waitingNs) {
        return 100 + 50 * (int) Math.min(6, Math.max(0, waitingNs) / (10 * SECOND));
    }

    public static Map<String, Object> snapshot() {
        return Map.of("classicQuestions", 10, "classicSeconds", 20, "speedSeconds", 120, "speedQuestionSeconds", 15,
                "penaltySeconds", 3, "correctPoints", 10, "fastBonus", 5, "fastThresholdMs", 50, "reconnectSeconds", 15,
                "eloK", 24);
    }
}
