package net.revilodev.runic.synergy;

import net.revilodev.runic.stat.RuneStatType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class SynergyRegistryTest {
    @Test
    void furyAndBerserkHaveDistinctRecipesInEitherInputOrder() {
        var damage = SynergyRegistry.statId(RuneStatType.ATTACK_DAMAGE);
        var speed = SynergyRegistry.statId(RuneStatType.ATTACK_SPEED);
        var weakening = SynergyRegistry.statId(RuneStatType.WEAKENING_CHANCE);
        assertEquals(SynergyRegistry.BERSERK, SynergyRegistry.getResult(damage, speed).orElseThrow());
        assertEquals(SynergyRegistry.BERSERK, SynergyRegistry.getResult(speed, damage).orElseThrow());
        assertEquals(SynergyRegistry.EXECUTIONERS_FURY, SynergyRegistry.getResult(damage, weakening).orElseThrow());
        assertEquals(SynergyRegistry.EXECUTIONERS_FURY, SynergyRegistry.getResult(weakening, damage).orElseThrow());
        assertNotEquals(SynergyRegistry.BERSERK, SynergyRegistry.EXECUTIONERS_FURY);
    }
}
