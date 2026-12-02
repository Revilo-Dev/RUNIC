package net.revilodev.runic.runes;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EnhancementCapacityTest {
    @Test void lowerPowerEtchingsUseLessCapacityThanFullRunes() {
        assertEquals(14, EnhancementCapacity.statCost(7, 14));
        assertEquals(20, EnhancementCapacity.statCost(14, 14));
    }
    @Test void OverforgingIncreasesCostButCannotOverflowTheCalculation() {
        assertEquals(26, EnhancementCapacity.statCost(21, 14));
        assertEquals(32, EnhancementCapacity.statCost(Float.MAX_VALUE, 14));
        assertEquals(8, EnhancementCapacity.statCost(-10, 14));
    }
    @Test void differentStatUnitsHaveComparableCostsAtEqualQuality() {
        assertEquals(EnhancementCapacity.statCost(2, 4), EnhancementCapacity.statCost(50, 100));
    }
}
