package net.revilodev.runic.stat;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.revilodev.runic.RunicMod;

import java.util.EnumMap;
import java.util.Map;

public final class RuneStatDefinitions extends SimpleJsonResourceReloadListener {
    private static volatile Map<RuneStatType, RuneStatDefinition> loaded = Map.of();

    public RuneStatDefinitions() { super(new com.google.gson.GsonBuilder().setLenient().create(), "runic_stats"); }

    public static RuneStatDefinition get(RuneStatType type) {
        return loaded.getOrDefault(type, type.defaultDefinition());
    }

    public static boolean isAvailable(RuneStatType type) {
        return type != null && get(type).enabled();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects, ResourceManager manager, ProfilerFiller profiler) {
        EnumMap<RuneStatType, RuneStatDefinition> next = new EnumMap<>(RuneStatType.class);
        objects.forEach((id, element) -> {
            if (!element.isJsonObject()) return;
            RuneStatType type = RuneStatType.byId(id.getPath());
            if (type == null) {
                RunicMod.LOGGER.warn("Ignoring unknown runic stat definition {}", id);
                return;
            }
            try {
                RuneStatDefinition base = type.defaultDefinition();
                RuneStatDefinition parsed = RuneStatDefinition.CODEC.parse(JsonOps.INSTANCE, element)
                        .resultOrPartial(error -> RunicMod.LOGGER.warn("Invalid runic stat definition {}: {}", id, error))
                        .orElse(base);
                next.put(type, new RuneStatDefinition(
                        element.getAsJsonObject().has("min") ? parsed.min() : base.min(),
                        element.getAsJsonObject().has("max") ? parsed.max() : base.max(),
                        element.getAsJsonObject().has("etching_min") ? parsed.etchingMin() : base.etchingMin(),
                        element.getAsJsonObject().has("etching_max") ? parsed.etchingMax() : base.etchingMax(),
                        element.getAsJsonObject().has("cap") ? parsed.cap() : base.cap(),
                        element.getAsJsonObject().has("percent_based") ? parsed.percentBased() : base.percentBased(),
                        element.getAsJsonObject().has("roll_step") ? parsed.rollStep() : base.rollStep(),
                        element.getAsJsonObject().has("enabled") ? parsed.enabled() : base.enabled()));
            } catch (RuntimeException ex) {
                RunicMod.LOGGER.warn("Invalid runic stat definition {}", id, ex);
            }
        });
        loaded = Map.copyOf(next);
    }

}
