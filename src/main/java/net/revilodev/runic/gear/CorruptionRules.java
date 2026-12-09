package net.revilodev.runic.gear;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.revilodev.runic.RunicMod;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class CorruptionRules extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().setLenient().create();
    private static volatile Map<CorruptionBand, Double> negativeChance = Map.of();
    private static volatile Map<CorruptionBand, Double> positiveChance = Map.of();
    private static volatile Map<CorruptionBand, List<GearAttribute>> negativeAttributes = Map.of();
    private static volatile Map<CorruptionBand, List<GearAttribute>> positiveAttributes = Map.of();

    public CorruptionRules() {
        super(GSON, "corruption_rules");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects,
                         ResourceManager manager,
                         ProfilerFiller profiler) {
        EnumMap<CorruptionBand, Double> nextNegativeChance = new EnumMap<>(CorruptionBand.class);
        EnumMap<CorruptionBand, Double> nextPositiveChance = new EnumMap<>(CorruptionBand.class);
        EnumMap<CorruptionBand, List<GearAttribute>> nextNegativeAttributes = new EnumMap<>(CorruptionBand.class);
        EnumMap<CorruptionBand, List<GearAttribute>> nextPositiveAttributes = new EnumMap<>(CorruptionBand.class);
        objects.forEach((id, element) -> CorruptionRuleDefinition.CODEC.parse(JsonOps.INSTANCE, element)
                .resultOrPartial(error -> RunicMod.LOGGER.warn("Invalid corruption rule {}: {}", id, error))
                .ifPresent(definition -> {
                    readChances(definition.negativeChance(), nextNegativeChance);
                    readChances(definition.positiveChance(), nextPositiveChance);
                    readAttributes(definition.negativeAttributes(), nextNegativeAttributes);
                    readAttributes(definition.positiveAttributes(), nextPositiveAttributes);
                }));
        negativeChance = Map.copyOf(nextNegativeChance);
        positiveChance = Map.copyOf(nextPositiveChance);
        negativeAttributes = copyLists(nextNegativeAttributes);
        positiveAttributes = copyLists(nextPositiveAttributes);
    }

    public static double chance(CorruptionBand band, boolean negative, double fallback) {
        return (negative ? negativeChance : positiveChance).getOrDefault(band, fallback);
    }

    public static List<GearAttribute> attributes(CorruptionBand band, boolean negative, List<GearAttribute> fallback) {
        return (negative ? negativeAttributes : positiveAttributes).getOrDefault(band, fallback);
    }

    private static void readChances(Map<String, Double> values, Map<CorruptionBand, Double> target) {
        values.forEach((key, value) -> {
            CorruptionBand band = byId(key);
            if (band != null) target.put(band, Math.max(0.0D, Math.min(1.0D, value)));
        });
    }

    private static void readAttributes(Map<String, List<String>> values, Map<CorruptionBand, List<GearAttribute>> target) {
        values.forEach((key, ids) -> {
            CorruptionBand band = byId(key);
            if (band == null) return;
            List<GearAttribute> attributes = new ArrayList<>();
            ids.forEach(id -> GearAttribute.fromIdOptional(id).ifPresent(attributes::add));
            target.put(band, List.copyOf(attributes));
        });
    }

    private static CorruptionBand byId(String id) {
        for (CorruptionBand band : CorruptionBand.values()) if (band.id().equals(id)) return band;
        return null;
    }

    private static Map<CorruptionBand, List<GearAttribute>> copyLists(Map<CorruptionBand, List<GearAttribute>> source) {
        EnumMap<CorruptionBand, List<GearAttribute>> copy = new EnumMap<>(CorruptionBand.class);
        source.forEach((band, attributes) -> copy.put(band, List.copyOf(attributes)));
        return Map.copyOf(copy);
    }
}
