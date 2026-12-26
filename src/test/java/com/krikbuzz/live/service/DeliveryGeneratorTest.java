package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.ExtraType;
import org.junit.jupiter.api.Test;

import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeliveryGeneratorTest {

    @Test
    void generatesTheRequiredBattingOutcomesAndExtras() {
        DeliveryGenerator generator = new DeliveryGenerator(new ScriptedRandom(0, 40, 58, 67, 70, 82, 87, 93, 0,
                97, 4));

        assertOutcome(generator.nextOutcome(), 0, 0, ExtraType.NONE, false, true);
        assertOutcome(generator.nextOutcome(), 1, 0, ExtraType.NONE, false, true);
        assertOutcome(generator.nextOutcome(), 2, 0, ExtraType.NONE, false, true);
        assertOutcome(generator.nextOutcome(), 3, 0, ExtraType.NONE, false, true);
        assertOutcome(generator.nextOutcome(), 4, 0, ExtraType.NONE, false, true);
        assertOutcome(generator.nextOutcome(), 6, 0, ExtraType.NONE, false, true);
        assertOutcome(generator.nextOutcome(), 0, 0, ExtraType.NONE, true, true);
        assertOutcome(generator.nextOutcome(), 0, 1, ExtraType.WIDE, false, false);
        assertOutcome(generator.nextOutcome(), 4, 1, ExtraType.NO_BALL, false, false);
    }

    private void assertOutcome(
            DeliveryOutcome outcome,
            int runs,
            int extras,
            ExtraType extraType,
            boolean wicket,
            boolean legal) {
        assertEquals(runs, outcome.runsScored());
        assertEquals(extras, outcome.extras());
        assertEquals(extraType, outcome.extraType());
        assertEquals(wicket, outcome.wicket());
        assertEquals(legal, outcome.legalDelivery());
        assertTrue(outcome.totalRuns() >= 0);
    }

    private static final class ScriptedRandom implements RandomGenerator {

        private final int[] values;
        private int index;

        private ScriptedRandom(int... values) {
            this.values = values;
        }

        @Override
        public long nextLong() {
            return nextInt(Integer.MAX_VALUE);
        }

        @Override
        public int nextInt(int bound) {
            return Math.floorMod(values[index++], bound);
        }
    }
}
