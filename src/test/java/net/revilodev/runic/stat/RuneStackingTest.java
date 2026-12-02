package net.revilodev.runic.stat;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RuneStackingTest {
    @Test void successiveRunesContributeLessWithoutBecomingNegative() {
        assertEquals(1F, RuneStacking.multiplier(0));
        assertEquals(0.5F, RuneStacking.multiplier(1));
        assertEquals(1F / 3, RuneStacking.multiplier(2));
        for (int i = 1; i < 100; i++) {
            assertTrue(RuneStacking.multiplier(i) > 0);
            assertTrue(RuneStacking.multiplier(i) < RuneStacking.multiplier(i - 1));
        }
    }
    @Test void duplicateContributionStillRespectsStatCaps() {
        var base = RuneStats.single(RuneStatType.ATTACK_RANGE, 18);
        var add = RuneStats.single(RuneStatType.ATTACK_RANGE, 10 * RuneStacking.multiplier(1));
        assertEquals(20, RuneStats.combine(base, add).get(RuneStatType.ATTACK_RANGE));
    }
}
