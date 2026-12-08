package net.revilodev.runic.item;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FundamentalStatsTest {
    @Test void damageIncludesPlayerBaseAndRuneFlatBonus() {
        assertEquals(11, FundamentalStats.combine(1, 7 + 3, 0, 1));
    }
    @Test void speedAppliesPercentBonusesToEffectiveWeaponSpeed() {
        assertEquals(1.76, FundamentalStats.combine(4, -2.4, 0.1, 1), 0.00001);
    }
    @Test void rangeShowsAbsoluteReachRatherThanOnlyTheBonus() {
        assertEquals(3.3, FundamentalStats.combine(3, 0, 0.1, 1), 0.00001);
    }
}
