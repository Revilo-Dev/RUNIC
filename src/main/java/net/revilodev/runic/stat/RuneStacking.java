package net.revilodev.runic.stat;

import net.minecraft.world.item.ItemStack;
import net.revilodev.runic.RunicConfig;
import net.revilodev.runic.gear.RunicDataMigration;
import net.revilodev.runic.registry.ModDataComponents;

import java.util.EnumMap;
import java.util.Map;

public final class RuneStacking {
    public static final String KEY = "runic_stat_stacks";
    private RuneStacking() {}
    /** First rune 100%, second 50%, third 33.3%, and so on. */
    public static float multiplier(int existing) { return 1.0F / (Math.max(0, existing) + 1); }
    public static int count(ItemStack stack, RuneStatType type) {
        if (!RuneStats.get(stack).has(type)) return 0;
        RunicDataMigration.migrate(stack);
        Map<RuneStatType, Integer> stacks = stack.get(ModDataComponents.RUNE_STAT_STACKS.get());
        return Math.max(1, stacks == null ? 0 : stacks.getOrDefault(type, 0));
    }

    public static boolean canAdd(ItemStack stack, RuneStatType type) {
        return type != null && (RunicConfig.runeStacking() || !RuneStats.get(stack).has(type));
    }
    public static void increment(ItemStack stack, RuneStatType type, int previous) {
        if (type == null) return;
        RunicDataMigration.migrate(stack);
        EnumMap<RuneStatType, Integer> values = new EnumMap<>(RuneStatType.class);
        Map<RuneStatType, Integer> existing = stack.get(ModDataComponents.RUNE_STAT_STACKS.get());
        if (existing != null) values.putAll(existing);
        values.put(type, Math.max(1, previous + 1));
        stack.set(ModDataComponents.RUNE_STAT_STACKS.get(), Map.copyOf(values));
    }
}
