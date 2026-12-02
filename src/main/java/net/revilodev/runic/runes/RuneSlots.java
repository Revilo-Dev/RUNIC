package net.revilodev.runic.runes;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.revilodev.runic.RunicConfig;
import net.revilodev.runic.gear.RunicItemData;
import net.revilodev.runic.item.custom.RuneItem;
import net.revilodev.runic.stat.RuneStats;
import net.revilodev.runic.registry.ModDataComponents;

import static net.revilodev.runic.registry.ModDataComponents.DATA_COMPONENT_TYPES;

public final class RuneSlots {
    private static final String STORAGE_DRAWERS_NAMESPACE = "storagedrawers";

    // master config gate
    public static boolean enabled() {
        return !RunicConfig.disableRuneSlots();
    }

    // stored value wins over derived capacity
    public static int capacity(ItemStack stack) {
        if (!enabled()) return 0;
        var itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (isStorageDrawersItem(stack) || RunicConfig.isRuneSlotBlacklisted(itemId)) return 0;
        Integer configured = RunicConfig.runeSlotWhitelistCount(itemId);
        if (configured != null) return configured;
        Integer stored = stack.get(ModDataComponents.RUNE_SLOTS_CAPACITY.get());
        if (stored != null) return Math.max(0, stored);
        return RuneSlotCapacityData.capacity(stack);
    }

    public static int used(ItemStack stack) {
        if (!enabled()) return 0;
        Integer v = stack.get(ModDataComponents.RUNE_SLOTS_USED.get());
        return v == null ? 0 : Math.max(0, v);
    }

    // count all enhancement sources on the item
    public static int countAppliedEnhancements(ItemStack stack) {
        int total = 0;

        // stat runes count by stat entry
        RuneStats stats = RuneStats.get(stack);
        if (stats != null && !stats.isEmpty()) {
            for (var type : stats.view().keySet()) total += net.revilodev.runic.stat.RuneStacking.count(stack, type);
        }

        // effect enchants count by valid runic effect
        ItemEnchantments enchants = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!enchants.isEmpty()) {
            for (var entry : enchants.entrySet()) {
                if (RuneItem.isEffectEnchantment(entry.getKey()) && entry.getIntValue() > 0) {
                    total++;
                }
            }
        }

        // mythic runes use slots too
        total += RunicItemData.getMythicRunes(stack).size();

        return total;
    }

    public static void syncUsedToContents(ItemStack stack) {
        if (!enabled()) {
            if (stack.has(ModDataComponents.RUNE_SLOTS_USED.get())) {
                stack.set(ModDataComponents.RUNE_SLOTS_USED.get(), 0);
            }
            return;
        }

        if (isStorageDrawersItem(stack)
                || RunicConfig.isRuneSlotBlacklisted(BuiltInRegistries.ITEM.getKey(stack.getItem()))) {
            stack.set(ModDataComponents.RUNE_SLOTS_USED.get(), 0);
            return;
        }

        // never let used drift past what the item really has
        int derived = Math.min(capacity(stack), countAppliedEnhancements(stack));
        if (used(stack) != derived) {
            stack.set(ModDataComponents.RUNE_SLOTS_USED.get(), derived);
        }
    }

    public static int remaining(ItemStack stack) {
        if (!enabled()) return Integer.MAX_VALUE;
        int cap = capacity(stack);
        return Math.max(0, cap - used(stack));
    }


    // reserve one slot before applying an upgrade
    public static boolean tryConsumeSlot(ItemStack stack) {
        if (!enabled()) return true;
        int cap = capacity(stack);
        if (cap <= 0) return false;
        int u = used(stack);
        if (u >= cap) return false;

        // manual bump for flows that apply one enhancement at a time
        stack.set(ModDataComponents.RUNE_SLOTS_USED.get(), u + 1);
        return true;
    }

    public static void refundOne(ItemStack stack) {
        if (!enabled()) return;
        int u = used(stack);
        if (u > 0) stack.set(ModDataComponents.RUNE_SLOTS_USED.get(), u - 1);
    }

    // count extra slot inscriptions used
    public static int expansionsUsed(ItemStack stack) {
        Integer v = stack.get(ModDataComponents.RUNE_EXPANSIONS_USED.get());
        return v == null ? 0 : v;
    }

    // track one more expansion use
    public static void incrementExpansion(ItemStack stack) {
        int used = expansionsUsed(stack);
        stack.set(ModDataComponents.RUNE_EXPANSIONS_USED.get(), used + 1);
    }

    // explicit capacity override
    public static void addOneSlot(ItemStack stack) {
        if (!enabled()) return;
        if (isStorageDrawersItem(stack)
                || RunicConfig.isRuneSlotBlacklisted(BuiltInRegistries.ITEM.getKey(stack.getItem()))) return;
        int cap = capacity(stack);
        stack.set(ModDataComponents.RUNE_SLOTS_CAPACITY.get(), cap + 1);
    }


    // shrink capacity and clamp usage
    public static void removeOneSlot(ItemStack stack) {
        if (!enabled()) return;
        int cap = capacity(stack);
        if (cap <= 0) return;
        int newCap = Math.max(0, cap - 1);
        stack.set(ModDataComponents.RUNE_SLOTS_CAPACITY.get(), newCap);
        int used = used(stack);
        if (used > newCap) {
            stack.set(ModDataComponents.RUNE_SLOTS_USED.get(), newCap);
        }
    }

    public static Component bar(ItemStack stack) {
        if (!enabled()) return Component.literal("Rune slots disabled").withStyle(ChatFormatting.DARK_GRAY);
        int cap = capacity(stack);
        int u = used(stack);
        if (cap <= 0) return Component.literal("No rune slots").withStyle(ChatFormatting.DARK_GRAY);

        // filled then open slots
        int rem = Math.max(0, cap - u);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < u; i++) sb.append('\u2B24');
        for (int i = 0; i < rem; i++) sb.append('\u25EF');
        return Component.literal(sb.toString()).withStyle(ChatFormatting.AQUA);
    }

    /** Storage Drawers items must never receive RUNIC enhancement slots. */
    private static boolean isStorageDrawersItem(ItemStack stack) {
        return STORAGE_DRAWERS_NAMESPACE.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
    }

    private RuneSlots() {}
}
