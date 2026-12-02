package net.revilodev.runic.synergy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SynergyDamageTest {
    @Test
    void shatterUsesWeaponDamageAndHalvesBossDamage() {
        assertEquals(3.5F, SynergyDamage.shatter(10.0F, 0.35D, 1.0D, false), 0.0001F);
        assertEquals(1.75F, SynergyDamage.shatter(10.0F, 0.35D, 1.0D, true), 0.0001F);
    }

    @Test
    void shatterRemainsCappedUnderExtremePower() {
        assertEquals(12.0F, SynergyDamage.shatter(1000.0F, 1000.0D, 1000.0D, false));
        assertEquals(6.0F, SynergyDamage.shatter(1000.0F, 1000.0D, 1000.0D, true));
        assertEquals(0.0F, SynergyDamage.shatter(-10.0F, 0.35D, 1.0D, false));
    }

    @Test
    void penetrationOnlyRemovesTheRequestedShareOfArmorMitigation() {
        assertEquals(6.0F, SynergyDamage.remainingArmorReduction(8.0F, 0.25D));
        assertEquals(0.0F, SynergyDamage.remainingArmorReduction(0.0F, 0.25D));
        assertEquals(0.0F, SynergyDamage.remainingArmorReduction(8.0F, 2.0D));
        assertEquals(8.0F, SynergyDamage.remainingArmorReduction(8.0F, -1.0D));
    }
}
