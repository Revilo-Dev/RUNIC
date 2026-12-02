package net.revilodev.runic.synergy;

/** Bounded damage calculations shared by synergy effects. */
public final class SynergyDamage {
    private SynergyDamage() {}

    public static float shatter(float weaponDamage, double multiplier, double power, boolean boss) {
        double damage = Math.max(0.0F, weaponDamage) * Math.max(0.0D, multiplier) * Math.max(0.0D, power);
        // Health never increases this damage. Bosses take half damage, capped at six health.
        return (float) Math.min(boss ? 6.0D : 12.0D, damage * (boss ? 0.5D : 1.0D));
    }

    public static float remainingArmorReduction(float reduction, double penetration) {
        return (float) (reduction * (1.0D - Math.clamp(penetration, 0.0D, 1.0D)));
    }
}
