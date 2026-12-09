package net.revilodev.runic.gear;

import net.minecraft.world.item.ItemStack;
import net.revilodev.runic.RunicConfig;
import net.revilodev.runic.mythic.MythicRuneRegistry;
import net.revilodev.runic.registry.ModDataComponents;

import java.util.EnumMap;
import java.util.Map;

public final class GearAttributes {
    public static final int MAX_LEVEL = 10;

    private GearAttributes() {}

    public static int getLevel(ItemStack stack, GearAttribute attr) {
        RunicDataMigration.migrate(stack);
        Map<GearAttribute, Integer> attributes = stack.get(ModDataComponents.GEAR_ATTRIBUTES.get());
        return attributes == null ? 0 : Math.max(0, attributes.getOrDefault(attr, 0));
    }

    public static boolean has(ItemStack stack, GearAttribute attr) {
        return getLevel(stack, attr) > 0;
    }

    public static Map<GearAttribute, Integer> getAll(ItemStack stack) {
        RunicDataMigration.migrate(stack);
        Map<GearAttribute, Integer> stored = stack.get(ModDataComponents.GEAR_ATTRIBUTES.get());
        if (stored == null || stored.isEmpty()) return Map.of();
        EnumMap<GearAttribute, Integer> out = new EnumMap<>(GearAttribute.class);
        stored.forEach((attribute, level) -> { if (level != null && level > 0) out.put(attribute, level); });
        return Map.copyOf(out);
    }

    public static void addLevel(ItemStack stack, GearAttribute attr, int amount) {
        if (stack.isEmpty() || attr == null || amount == 0) return;
        RunicDataMigration.migrate(stack);
        EnumMap<GearAttribute, Integer> values = new EnumMap<>(GearAttribute.class);
        Map<GearAttribute, Integer> stored = stack.get(ModDataComponents.GEAR_ATTRIBUTES.get());
        if (stored != null) values.putAll(stored);
        int next = Math.max(0, Math.min(MAX_LEVEL, values.getOrDefault(attr, 0) + amount));
        if (next == 0) values.remove(attr); else values.put(attr, next);
        if (values.isEmpty()) stack.remove(ModDataComponents.GEAR_ATTRIBUTES.get());
        else stack.set(ModDataComponents.GEAR_ATTRIBUTES.get(), Map.copyOf(values));
    }

    public static int getCursedAppliedLevel(ItemStack stack) {
        return Math.max(0, stack.getOrDefault(ModDataComponents.CURSED_APPLIED_LEVEL.get(), 0));
    }

    public static void setCursedAppliedLevel(ItemStack stack, int level) {
        int value = Math.max(0, Math.min(MAX_LEVEL, level));
        if (value == 0) stack.remove(ModDataComponents.CURSED_APPLIED_LEVEL.get());
        else stack.set(ModDataComponents.CURSED_APPLIED_LEVEL.get(), value);
    }

    public static float cursedMultiplier(ItemStack stack) {
        int level = getLevel(stack, GearAttribute.CURSED);
        return level <= 0 ? 1.0F : (float) Math.pow(0.95D, level);
    }

    public static float ancientMultiplier(ItemStack stack) {
        int level = getLevel(stack, GearAttribute.ANCIENT);
        return level <= 0 ? 1.0F : 1.0F + ((float) RunicConfig.ancientEnhancementPowerBonusPercent() / 100.0F * level);
    }

    public static float harmonizedMultiplier(ItemStack stack) {
        int level = getLevel(stack, GearAttribute.HARMONIZED);
        if (level <= 0) return (float) MythicRuneRegistry.dominionSynergyMultiplier(stack);
        return (1.0F + ((float) RunicConfig.harmonizedSynergyPowerBonusPercent() / 100.0F * level))
                * (float) MythicRuneRegistry.dominionSynergyMultiplier(stack);
    }

    public static float enhancementMultiplier(ItemStack stack) {
        return cursedMultiplier(stack) * ancientMultiplier(stack) * (float) MythicRuneRegistry.dominionMultiplier(stack);
    }

    public static float nextCurseChance(ItemStack stack, float baseChance) {
        int level = getLevel(stack, GearAttribute.CURSED);
        return level <= 0 ? baseChance : Math.max(0.0F, baseChance - level * 0.10F);
    }
}
