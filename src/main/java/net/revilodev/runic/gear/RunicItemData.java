package net.revilodev.runic.gear;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.revilodev.runic.RunicConfig;
import net.revilodev.runic.registry.ModDataComponents;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class RunicItemData {
    private RunicItemData() {}

    private static RunicState state(ItemStack stack) {
        RunicDataMigration.migrate(stack);
        return stack.getOrDefault(ModDataComponents.RUNIC_STATE.get(), RunicState.EMPTY);
    }

    private static void setState(ItemStack stack, RunicState state) {
        if (state == null || state.equals(RunicState.EMPTY)) stack.remove(ModDataComponents.RUNIC_STATE.get());
        else stack.set(ModDataComponents.RUNIC_STATE.get(), state);
    }

    public static int getCorruption(ItemStack stack) { return Math.min(RunicConfig.exhaustedCorruptionThreshold(), state(stack).corruption()); }

    public static void setCorruption(ItemStack stack, int value) {
        int next = Math.max(0, Math.min(RunicConfig.exhaustedCorruptionThreshold(), value));
        setState(stack, state(stack).withCorruption(next));
        if (next >= RunicConfig.exhaustedCorruptionThreshold()) GearAttributes.addLevel(stack, GearAttribute.EXHAUSTED, 1);
    }

    public static void addCorruption(ItemStack stack, int amount) {
        if (amount == 0) return;
        int previous = getCorruption(stack);
        setCorruption(stack, previous + amount);
        int current = getCorruption(stack);
        if (amount > 0 && current > previous) rollCorruptionConsequences(stack, previous, current);
    }

    public static boolean isFullyCorrupted(ItemStack stack) { return getCorruption(stack) >= RunicConfig.exhaustedCorruptionThreshold(); }
    public static boolean isExhausted(ItemStack stack) { return GearAttributes.has(stack, GearAttribute.EXHAUSTED) || isFullyCorrupted(stack); }
    public static boolean hasFractured(ItemStack stack) { return GearAttributes.has(stack, GearAttribute.FRACTURED); }

    public static int getSynergyPotential(ItemStack stack) {
        return GearAttributes.has(stack, GearAttribute.DISSONANT) ? 0 : Math.min(RunicConfig.maxSynergyPotential(), state(stack).synergyPotential());
    }

    public static void setSynergyPotential(ItemStack stack, int value) {
        int next = Math.max(0, Math.min(RunicConfig.maxSynergyPotential(), value));
        setState(stack, state(stack).withSynergyPotential(GearAttributes.has(stack, GearAttribute.DISSONANT) ? 0 : next));
    }

    public static void addSynergyPotential(ItemStack stack, int amount) { if (amount != 0) setSynergyPotential(stack, getSynergyPotential(stack) + amount); }

    public static double getSynergyChance(ItemStack stack) {
        return Math.min(RunicConfig.maxSynergyChance(), RunicConfig.baseSynergyChance() + getSynergyPotential(stack) * RunicConfig.synergyPotentialBonus());
    }

    public static List<ResourceLocation> getSynergies(ItemStack stack) { return state(stack).synergies(); }
    public static boolean hasSynergy(ItemStack stack, ResourceLocation id) { return id != null && getSynergies(stack).contains(id); }

    public static void addSynergy(ItemStack stack, ResourceLocation id) {
        if (id == null || hasSynergy(stack, id)) return;
        List<ResourceLocation> values = new ArrayList<>(getSynergies(stack));
        values.add(id);
        setState(stack, state(stack).withSynergies(values));
    }

    public static void removeSynergy(ItemStack stack, ResourceLocation id) {
        if (id == null) return;
        List<ResourceLocation> values = new ArrayList<>(getSynergies(stack));
        if (values.remove(id)) setState(stack, state(stack).withSynergies(values));
    }

    public static void clearSynergies(ItemStack stack) { setState(stack, state(stack).withSynergies(List.of())); }
    public static void clearMythicRunes(ItemStack stack) { setState(stack, state(stack).withMythicRunes(List.of())); }
    public static List<ResourceLocation> getMythicRunes(ItemStack stack) { return state(stack).mythicRunes(); }
    public static boolean hasMythicRune(ItemStack stack, ResourceLocation id) { return id != null && getMythicRunes(stack).contains(id); }

    public static void addMythicRune(ItemStack stack, ResourceLocation id) {
        if (id == null || hasMythicRune(stack, id)) return;
        List<ResourceLocation> values = new ArrayList<>(getMythicRunes(stack));
        values.add(id);
        setState(stack, state(stack).withMythicRunes(values));
    }

    public static boolean hasRelicSocket(ItemStack stack) { return state(stack).relicSocket(); }
    public static boolean hasEmptyRelicSocket(ItemStack stack) { return hasRelicSocket(stack) && !hasRelic(stack); }
    public static boolean hasRelic(ItemStack stack) { return state(stack).relic().isPresent(); }
    public static ResourceLocation getRelicId(ItemStack stack) { return state(stack).relic().orElse(null); }

    public static void setRelicSocket(ItemStack stack, boolean value) {
        RunicState current = state(stack);
        setState(stack, current.withRelic(value, value ? current.relic() : java.util.Optional.empty()));
    }

    public static void setRelic(ItemStack stack, ResourceLocation id) {
        RunicState current = state(stack);
        setState(stack, current.withRelic(true, java.util.Optional.ofNullable(id)));
    }

    public static void clearRelic(ItemStack stack) { setState(stack, state(stack).withRelic(true, java.util.Optional.empty())); }
    public static CorruptionBand getCorruptionBand(ItemStack stack) { return isExhausted(stack) ? CorruptionBand.EXHAUSTED : CorruptionBand.fromPercent(getCorruptionPercent(stack)); }
    public static boolean isStable(ItemStack stack) { return getCorruptionBand(stack) == CorruptionBand.STABLE; }
    public static boolean isTainted(ItemStack stack) { return getCorruptionBand(stack) == CorruptionBand.TAINTED; }
    public static boolean isCorrupted(ItemStack stack) { return getCorruptionBand(stack) == CorruptionBand.CORRUPTED; }
    public static boolean isCritical(ItemStack stack) { return getCorruptionBand(stack) == CorruptionBand.CRITICAL; }
    public static int getCorruptionPercent(ItemStack stack) { return (int) Math.round(getCorruption(stack) * 100.0D / Math.max(1, RunicConfig.exhaustedCorruptionThreshold())); }

    private static void rollCorruptionConsequences(ItemStack stack, int previous, int current) {
        if (stack.isEmpty() || current <= previous || isExhausted(stack)) return;
        CorruptionBand band = getCorruptionBand(stack);
        if (band == CorruptionBand.STABLE || band == CorruptionBand.EXHAUSTED) return;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (RunicConfig.corruptionEnableNegativeAttributes() && random.nextDouble() < negativeRollChance(band)) rollAttribute(stack, negativePool(band), true, random);
        if (RunicConfig.corruptionEnablePositiveAttributes() && random.nextDouble() < positiveRollChance(band)) rollAttribute(stack, positivePool(band), false, random);
    }

    private static void rollAttribute(ItemStack stack, List<GearAttribute> pool, boolean negative, ThreadLocalRandom random) {
        if (pool.isEmpty()) return;
        List<GearAttribute> available = new ArrayList<>(pool);
        Collections.shuffle(available, random);
        for (GearAttribute attr : available) if (GearAttributes.getLevel(stack, attr) <= 0) { GearAttributes.addLevel(stack, attr, 1); return; }
        if (!negative) GearAttributes.addLevel(stack, available.get(0), 1);
    }

    private static double negativeRollChance(CorruptionBand band) {
        double fallback = switch (band) { case TAINTED -> RunicConfig.taintedNegativeAttributeRollChance(); case CORRUPTED -> RunicConfig.corruptedNegativeAttributeRollChance(); case CRITICAL -> RunicConfig.criticalNegativeAttributeRollChance(); default -> RunicConfig.stableCorruptionAttributeRollChance(); };
        return CorruptionRules.chance(band, true, fallback);
    }
    private static double positiveRollChance(CorruptionBand band) {
        double fallback = switch (band) { case TAINTED -> RunicConfig.taintedPositiveAttributeRollChance(); case CORRUPTED -> RunicConfig.corruptedPositiveAttributeRollChance(); case CRITICAL -> RunicConfig.criticalPositiveAttributeRollChance(); default -> 0.0D; };
        return CorruptionRules.chance(band, false, fallback);
    }
    private static List<GearAttribute> negativePool(CorruptionBand band) {
        List<GearAttribute> fallback = switch (band) { case TAINTED -> List.of(GearAttribute.BRITTLE, GearAttribute.FRACTURED, GearAttribute.INSTABLE); case CORRUPTED -> List.of(GearAttribute.BRITTLE, GearAttribute.FRACTURED, GearAttribute.INSTABLE, GearAttribute.CHAOTIC); case CRITICAL -> List.of(GearAttribute.BRITTLE, GearAttribute.FRACTURED, GearAttribute.INSTABLE, GearAttribute.CHAOTIC, GearAttribute.CURSED); default -> List.of(); };
        return CorruptionRules.attributes(band, true, fallback);
    }
    private static List<GearAttribute> positivePool(CorruptionBand band) {
        List<GearAttribute> fallback = switch (band) { case CORRUPTED -> List.of(GearAttribute.REINFORCED, GearAttribute.TEMPERED); case CRITICAL -> List.of(GearAttribute.REINFORCED, GearAttribute.TEMPERED, GearAttribute.ANCIENT, GearAttribute.HARMONIZED); default -> List.of(); };
        return CorruptionRules.attributes(band, false, fallback);
    }
}
