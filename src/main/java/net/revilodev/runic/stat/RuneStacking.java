package net.revilodev.runic.stat;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class RuneStacking {
    public static final String KEY = "runic_stat_stacks";
    private RuneStacking() {}
    /** First rune 100%, second 50%, third 33.3%, and so on. */
    public static float multiplier(int existing) { return 1.0F / (Math.max(0, existing) + 1); }
    public static int count(ItemStack stack, RuneStatType type) {
        if (!RuneStats.get(stack).has(type)) return 0;
        return Math.max(1, stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(KEY).getInt(type.id()));
    }
    public static void increment(ItemStack stack, RuneStatType type, int previous) {
        CompoundTag root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag counts = root.getCompound(KEY);
        counts.putInt(type.id(), previous + 1); root.put(KEY, counts);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }
}
