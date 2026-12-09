package net.revilodev.runic.api;

import net.minecraft.world.item.ItemStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.RandomSource;

import java.util.function.BiPredicate;

public final class RunicUpgradeType {
    @FunctionalInterface
    public interface Applier {
        boolean apply(ItemStack stack, RunicUpgrade upgrade, HolderLookup.Provider registries, RandomSource random);
    }
    private final int slotCost;
    private final boolean consumesSlot;
    private final BiPredicate<ItemStack, RunicUpgrade> validator;
    private final Applier applier;

    public RunicUpgradeType(int slotCost, boolean consumesSlot, BiPredicate<ItemStack, RunicUpgrade> validator) {
        this(slotCost, consumesSlot, validator, null);
    }

    public RunicUpgradeType(int slotCost, boolean consumesSlot, BiPredicate<ItemStack, RunicUpgrade> validator, Applier applier) {
        this.slotCost = Math.max(0, slotCost);
        this.consumesSlot = consumesSlot;
        this.validator = validator == null ? (stack, upgrade) -> true : validator;
        this.applier = applier;
    }

    public int slotCost() { return slotCost; }
    public boolean consumesSlot() { return consumesSlot; }
    public boolean accepts(ItemStack stack, RunicUpgrade upgrade) { return validator.test(stack, upgrade); }
    public boolean apply(ItemStack stack, RunicUpgrade upgrade, HolderLookup.Provider registries, RandomSource random) {
        return applier != null && applier.apply(stack, upgrade, registries, random);
    }
}
