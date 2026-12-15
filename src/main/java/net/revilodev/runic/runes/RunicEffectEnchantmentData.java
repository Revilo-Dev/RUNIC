package net.revilodev.runic.runes;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.revilodev.runic.RunicMod;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;

public final class RunicEffectEnchantmentData extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().setLenient().create();
    private static final String FOLDER = "runic_effects";
    private static volatile Map<Identifier, RunicEffectBehavior> behaviors = Map.of();

    public RunicEffectEnchantmentData() {
        super(GSON, FOLDER);
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> objects,
                         ResourceManager manager,
                         ProfilerFiller profiler) {
        Set<Identifier> additions = new HashSet<>();
        Set<Identifier> removals = new HashSet<>();
        Map<Identifier, RunicEffectBehavior> nextBehaviors = new HashMap<>();

        objects.forEach((source, element) -> {
            if (!element.isJsonObject()) {
                RunicMod.LOGGER.warn("RunicEffects: {} is not a JSON object", source);
                return;
            }
            var json = element.getAsJsonObject();
            Set<Identifier> fileAdditions = new HashSet<>();
            RunicEffectBehavior.CODEC.parse(JsonOps.INSTANCE, element).result().ifPresent(value -> {
                nextBehaviors.put(source, value);
                readIdArray(json.get("effects"), fileAdditions, source, "effects");
                readIdArray(json.get("add"), fileAdditions, source, "add");
                fileAdditions.forEach(id -> nextBehaviors.put(id, value));
            });
            readIdArray(json.get("effects"), additions, source, "effects");
            readIdArray(json.get("add"), additions, source, "add");
            readIdArray(json.get("remove"), removals, source, "remove");
        });

        RunicEffectEnchantments.replaceDatapackEffects(additions, removals);
        behaviors = Map.copyOf(nextBehaviors);
        RunicMod.LOGGER.info("Loaded {} datapack runic effect enchantments and {} removals.",
                additions.size(), removals.size());
    }

    public static RunicEffectBehavior behavior(Identifier id) {
        return behaviors.getOrDefault(id, RunicEffectBehavior.DEFAULT);
    }

    // reads id array
    private static void readIdArray(JsonElement element,
                                    Set<Identifier> target,
                                    Identifier source,
                                    String field) {
        if (element == null) {
            return;
        }
        if (!element.isJsonArray()) {
            RunicMod.LOGGER.warn("RunicEffects: '{}' in {} must be an array", field, source);
            return;
        }
        element.getAsJsonArray().forEach(value -> {
            if (!value.isJsonPrimitive()) {
                return;
            }
            Identifier id = Identifier.tryParse(value.getAsString());
            if (id == null) {
                RunicMod.LOGGER.warn("RunicEffects: invalid enchantment id '{}' in {}", value.getAsString(), source);
                return;
            }
            target.add(id);
        });
    }
}
