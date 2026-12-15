package net.revilodev.runic.runes;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.revilodev.runic.RunicConfig;
import net.revilodev.runic.gear.RunicItemData;
import net.revilodev.runic.stat.RuneStats;

/** Power budget calculated from actual item contents, never from client-supplied totals. */
public final class EnhancementCapacity {
    private EnhancementCapacity() {}
    public static boolean enabled() { return RunicConfig.USE_CAPACITY_SYSTEM.get(); }
    public static int maximum(ItemStack stack) {
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        for (String entry : RunicConfig.ITEM_CAPACITIES.get()) {
            String[] parts = entry.split("=", 2);
            if (parts.length == 2 && parts[0].trim().equals(id)) {
                try { return Math.max(1, Integer.parseInt(parts[1].trim())); }
                catch (NumberFormatException ignored) { }
            }
        }
        return RunicConfig.ENHANCEMENT_CAPACITY.get();
    }
    private static int cost(String id, int fallback) {
        for (String entry : RunicConfig.CAPACITY_COSTS.get()) {
            String[] parts = entry.split("=", 2);
            if (parts.length == 2 && parts[0].trim().equals(id)) {
                try { return Math.max(0, Integer.parseInt(parts[1].trim())); }
                catch (NumberFormatException ignored) { }
            }
        }
        return fallback;
    }
    public static int used(ItemStack stack) {
        int total = 0;
        for (var entry : RuneStats.get(stack).view().entrySet()) {
            int count = net.revilodev.runic.stat.RuneStacking.count(stack, entry.getKey());
            double weight = 0;
            for (int i = 0; i < Math.min(count, 10000); i++) weight += net.revilodev.runic.stat.RuneStacking.multiplier(i);
            float averageFullRoll = (float) (entry.getValue() / Math.max(1, weight));
            total += (int) Math.ceil(cost("runic:stat/" + entry.getKey().id(),
                    statCost(averageFullRoll, entry.getKey().maxPercent())) * weight);
        }
        total += enchantmentCost(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        total += enchantmentCost(stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY));
        for (var id : RunicItemData.getMythicRunes(stack)) total += cost(id.toString(), 25);
        return total;
    }
    public static boolean exceeds(ItemStack stack) { return enabled() && used(stack) > maximum(stack); }
    public static int statCost(float value, float runeMaximum) {
        double quality = Math.clamp(value / Math.max(0.1F, runeMaximum), 0.0, 2.0);
        return (int) Math.ceil(8 + 12 * quality);
    }

    private static int enchantmentCost(ItemEnchantments enchantments) {
        int total = 0;
        for (var entry : enchantments.entrySet()) {
            var key = entry.getKey().unwrapKey();
            if (key.isPresent()) total += cost(key.get().identifier().toString(), entry.getIntValue() * 10);
        }
        return total;
    }
}
