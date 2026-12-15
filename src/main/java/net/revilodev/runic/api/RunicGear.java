package net.revilodev.runic.api;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.revilodev.runic.gear.GearAttribute;
import net.revilodev.runic.gear.GearAttributes;
import net.revilodev.runic.gear.RunicItemData;
import net.revilodev.runic.item.custom.RuneItem;
import net.revilodev.runic.runes.RuneSlots;
import net.revilodev.runic.stat.RuneStacking;
import net.revilodev.runic.stat.RuneStats;
import net.revilodev.runic.stat.RuneStatType;

public final class RunicGear {
    private RunicGear() {}

    public static RuneStats addStats(ItemStack gear, RuneStats template, RandomSource random, boolean etching) {
        if (gear.isEmpty() || template == null || template.isEmpty()) return RuneStats.empty();
        RuneSlots.syncUsedToContents(gear);
        if (RuneSlots.enabled() && RuneSlots.remaining(gear) < 1) return RuneStats.empty();
        RuneStats before = RuneStats.get(gear);
        for (RuneStatType type : template.view().keySet()) {
            if (!RuneStacking.canAdd(gear, type)) return RuneStats.empty();
        }
        RuneStats rolled = RuneStats.rollForApplication(template, random, etching);
        RuneStats result = RuneStats.combine(before, rolled);
        RuneStats.set(gear, result);
        for (RuneStatType type : rolled.view().keySet()) {
            int previous = before.has(type) ? RuneStacking.count(gear, type) : 0;
            RuneStacking.increment(gear, type, previous);
        }
        RuneSlots.syncUsedToContents(gear);
        return rolled;
    }

    public static void setBaseStats(ItemStack gear, RuneStats stats) {
        if (gear.isEmpty()) return;
        RuneStats.set(gear, stats);
        RuneSlots.syncUsedToContents(gear);
    }

    public static boolean addEffect(ItemStack gear, Holder<Enchantment> enchantment, int level) {
        if (gear.isEmpty() || enchantment == null || !RuneItem.isEffectEnchantment(enchantment)) return false;
        RuneSlots.syncUsedToContents(gear);
        if (RuneSlots.enabled() && RuneSlots.remaining(gear) < 1) return false;
        int clamped = RuneItem.clampEffectLevel(enchantment, level);
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(
                gear.getOrDefault(net.minecraft.core.component.DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        mutable.set(enchantment, clamped);
        gear.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS, mutable.toImmutable());
        RuneSlots.syncUsedToContents(gear);
        return true;
    }

    public static void addInscription(ItemStack gear, GearAttribute attribute, int levels) {
        if (gear.isEmpty() || attribute == null || levels == 0) return;
        GearAttributes.addLevel(gear, attribute, levels);
        RuneSlots.syncUsedToContents(gear);
    }

    public static void addMythic(ItemStack gear, Identifier id) {
        if (gear.isEmpty() || id == null) return;
        RuneSlots.syncUsedToContents(gear);
        if (RuneSlots.enabled() && RuneSlots.remaining(gear) < 1) return;
        RunicItemData.addMythicRune(gear, id);
        RuneSlots.syncUsedToContents(gear);
    }

    public static boolean hasRunicData(ItemStack gear) {
        return !RuneStats.get(gear).isEmpty()
                || !RunicItemData.getMythicRunes(gear).isEmpty()
                || !GearAttributes.getAll(gear).isEmpty()
                || !gear.getOrDefault(net.minecraft.core.component.DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty();
    }
}
