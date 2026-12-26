package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.ExtraType;
import org.springframework.stereotype.Component;

import java.util.random.RandomGenerator;

@Component
public class DeliveryGenerator {

    private static final int[] BAT_RUNS = {0, 1, 2, 3, 4, 6};

    private final RandomGenerator random;

    public DeliveryGenerator() {
        this(RandomGenerator.getDefault());
    }

    DeliveryGenerator(RandomGenerator random) {
        this.random = random;
    }

    public DeliveryOutcome nextOutcome() {
        int roll = random.nextInt(100);
        if (roll < 40) {
            return outcome(0, 0, ExtraType.NONE, false, "No run");
        }
        if (roll < 58) {
            return outcome(1, 0, ExtraType.NONE, false, "1 run");
        }
        if (roll < 67) {
            return outcome(2, 0, ExtraType.NONE, false, "2 runs");
        }
        if (roll < 70) {
            return outcome(3, 0, ExtraType.NONE, false, "3 runs");
        }
        if (roll < 82) {
            return outcome(4, 0, ExtraType.NONE, false, "FOUR!");
        }
        if (roll < 87) {
            return outcome(6, 0, ExtraType.NONE, false, "SIX!");
        }
        if (roll < 93) {
            return outcome(0, 0, ExtraType.NONE, true, "WICKET!");
        }
        if (roll < 97) {
            int wideRuns = 1 + random.nextInt(2);
            return outcome(0, wideRuns, ExtraType.WIDE, false,
                    wideRuns == 1 ? "Wide" : "Wide, " + wideRuns + " runs");
        }
        int batRuns = BAT_RUNS[random.nextInt(BAT_RUNS.length)];
        return outcome(batRuns, 1, ExtraType.NO_BALL, false,
                batRuns == 0 ? "No-ball" : "No-ball, " + batRuns + " off the bat");
    }

    private DeliveryOutcome outcome(
            int runs, int extras, ExtraType extraType, boolean wicket, String commentary) {
        return new DeliveryOutcome(runs, extras, extraType, wicket, commentary);
    }
}
