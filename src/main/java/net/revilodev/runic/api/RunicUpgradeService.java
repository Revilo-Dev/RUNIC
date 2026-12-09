package net.revilodev.runic.api;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.common.NeoForge;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.event.RunicUpgradeAttemptEvent;
import net.revilodev.runic.event.RunicUpgradeRejectedEvent;
import net.revilodev.runic.gear.GearAttribute;
import net.revilodev.runic.gear.GearAttributes;
import net.revilodev.runic.item.custom.RuneItem;
import net.revilodev.runic.mythic.MythicRuneRegistry;
import net.revilodev.runic.registry.ModDataComponents;
import net.revilodev.runic.registry.ModRunicUpgradeTypes;
import net.revilodev.runic.runes.EnhancementCapacity;
import net.revilodev.runic.runes.RuneAttributeApplier;
import net.revilodev.runic.runes.RuneSlots;
import net.revilodev.runic.stat.RuneStatType;
import net.revilodev.runic.stat.RuneStats;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class RunicUpgradeService {
    public enum Reason { NONE, EMPTY_STACK, UNKNOWN_TYPE, INVALID_UPGRADE, NO_SLOTS, CAPACITY_EXCEEDED, INVALID_TARGET, CANCELLED }

    private static final ResourceLocation STAT = id("stat");
    private static final ResourceLocation EFFECT = id("effect");
    private static final ResourceLocation MYTHIC = id("mythic");
    private static final ResourceLocation ATTRIBUTE = id("attribute");

    private RunicUpgradeService() {}

    public static RunicUpgradePreview preview(ItemStack stack, RunicUpgrade upgrade,
                                               HolderLookup.Provider registries, RandomSource random) {
        if (stack == null || stack.isEmpty()) return RunicUpgradePreview.rejected(Reason.EMPTY_STACK, ItemStack.EMPTY);
        if (upgrade == null) return RunicUpgradePreview.rejected(Reason.INVALID_UPGRADE, stack);
        RunicUpgradeType type = ModRunicUpgradeTypes.REGISTRY.get(upgrade.type());
        if (type == null) return RunicUpgradePreview.rejected(Reason.UNKNOWN_TYPE, stack);
        if (!type.accepts(stack, upgrade)) return RunicUpgradePreview.rejected(Reason.INVALID_UPGRADE, stack);
        if (type.consumesSlot()) {
            RuneSlots.syncUsedToContents(stack);
            if (RuneSlots.remaining(stack) < type.slotCost()) return RunicUpgradePreview.rejected(Reason.NO_SLOTS, stack);
        }

        ItemStack candidate = stack.copy();
        if (!applyKnown(candidate, type, upgrade, registries, random)) {
            if (!type.apply(candidate, upgrade, registries, random)) return RunicUpgradePreview.rejected(Reason.INVALID_TARGET, stack);
        }
        if (EnhancementCapacity.exceeds(candidate)) return RunicUpgradePreview.rejected(Reason.CAPACITY_EXCEEDED, stack);
        RuneSlots.syncUsedToContents(candidate);
        int remaining = RuneSlots.remaining(candidate);
        return new RunicUpgradePreview(true, Reason.NONE, candidate, type.slotCost(), remaining,
                EnhancementCapacity.used(candidate), EnhancementCapacity.maximum(candidate));
    }

    public static RunicUpgradePreview apply(ItemStack stack, RunicUpgrade upgrade,
                                             HolderLookup.Provider registries, RandomSource random) {
        if (stack == null || upgrade == null) return RunicUpgradePreview.rejected(Reason.INVALID_UPGRADE, stack == null ? ItemStack.EMPTY : stack);
        RunicUpgradeAttemptEvent attempt = NeoForge.EVENT_BUS.post(new RunicUpgradeAttemptEvent(stack, upgrade));
        if (attempt.isCanceled()) {
            return reject(stack, upgrade, Reason.CANCELLED);
        }
        RunicUpgradePreview preview = preview(stack, upgrade, registries, random);
        if (!preview.allowed()) return reject(stack, upgrade, preview.reason());
        stack.applyComponents(preview.result().getComponents());
        List<RunicUpgrade> applied = new ArrayList<>(stack.getOrDefault(ModDataComponents.RUNIC_UPGRADES.get(), List.of()));
        applied.add(upgrade);
        stack.set(ModDataComponents.RUNIC_UPGRADES.get(), List.copyOf(applied));
        rebuildDerivedState(stack);
        return new RunicUpgradePreview(true, Reason.NONE, stack.copy(), preview.slotCost(), preview.remainingSlots(),
                EnhancementCapacity.used(stack), EnhancementCapacity.maximum(stack));
    }

    public static void rebuildDerivedState(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return;
        RuneAttributeApplier.rebuild(stack, RuneStats.get(stack));
        RuneSlots.syncUsedToContents(stack);
    }

    private static RunicUpgradePreview reject(ItemStack stack, RunicUpgrade upgrade, Reason reason) {
        NeoForge.EVENT_BUS.post(new RunicUpgradeRejectedEvent(stack, upgrade, reason));
        return RunicUpgradePreview.rejected(reason, stack);
    }

    private static boolean applyKnown(ItemStack stack, RunicUpgradeType type, RunicUpgrade upgrade,
                                      HolderLookup.Provider registries, RandomSource random) {
        if (type == ModRunicUpgradeTypes.STAT.get() || STAT.equals(upgrade.type())) {
            Optional<RuneStatType> stat = upgrade.key().map(key -> RuneStatType.byId(key.getPath()));
            return stat.isPresent()
                    && !RunicGear.addStats(stack, RuneStats.single(stat.get(), upgrade.value() == 0.0F ? -1.0F : upgrade.value()), random, false).isEmpty();
        }
        if (type == ModRunicUpgradeTypes.ATTRIBUTE.get() || ATTRIBUTE.equals(upgrade.type())) {
            Optional<GearAttribute> attribute = upgrade.key().flatMap(key -> GearAttribute.fromIdOptional(key.getPath()));
            if (attribute.isEmpty()) return false;
            GearAttributes.addLevel(stack, attribute.get(), upgrade.level());
            return true;
        }
        if (type == ModRunicUpgradeTypes.MYTHIC.get() || MYTHIC.equals(upgrade.type())) {
            if (upgrade.key().isEmpty() || !MythicRuneRegistry.isKnown(upgrade.key().get())
                    || !MythicRuneRegistry.canApplyTo(stack, upgrade.key().get())) return false;
            RunicGear.addMythic(stack, upgrade.key().get());
            return true;
        }
        if (type == ModRunicUpgradeTypes.EFFECT.get() || EFFECT.equals(upgrade.type())) {
            if (upgrade.key().isEmpty()) return false;
            Holder<Enchantment> holder = registries.lookupOrThrow(Registries.ENCHANTMENT)
                    .get(ResourceKey.create(Registries.ENCHANTMENT, upgrade.key().get())).orElse(null);
            return holder != null && RuneItem.isEffectEnchantment(holder)
                    && RunicGear.addEffect(stack, holder, upgrade.level());
        }
        return false;
    }

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(RunicMod.MOD_ID, path); }
}
