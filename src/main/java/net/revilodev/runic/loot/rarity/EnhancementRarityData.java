package net.revilodev.runic.loot.rarity;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import com.mojang.serialization.JsonOps;
import net.minecraft.util.profiling.ProfilerFiller;
import net.revilodev.runic.RunicMod;

import java.util.HashMap;
import java.util.Map;

public class EnhancementRarityData extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().setLenient().create();
    public static final String FOLDER = "rarities";

    public EnhancementRarityData() {
        super(GSON, FOLDER);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects,
                         ResourceManager rm,
                         ProfilerFiller profiler) {
        Map<ResourceLocation, EnhancementRarity> tmp = new HashMap<>();
        Map<EnhancementRarity, Integer> weights = new HashMap<>();
        EnhancementRarity def = EnhancementRarity.COMMON;

        for (Map.Entry<ResourceLocation, JsonElement> source : objects.entrySet()) {
            EnhancementRarityDefinition definition = EnhancementRarityDefinition.CODEC
                    .parse(JsonOps.INSTANCE, source.getValue())
                    .resultOrPartial(error -> RunicMod.LOGGER.warn("Invalid rarity definition {}: {}", source.getKey(), error))
                    .orElse(null);
            if (definition == null) continue;
            def = definition.defaultRarity();
            weights.putAll(definition.weights());
            definition.entries().forEach((key, rarity) -> {
                ResourceLocation id = ResourceLocation.tryParse(key);
                if (id != null) tmp.put(id, rarity);
                else RunicMod.LOGGER.warn("Invalid rarity entry '{}' in {}", key, source.getKey());
            });
        }

        EnhancementRarities.replaceAll(tmp, def, weights);
        RunicMod.LOGGER.info("Loaded {} enhancement rarity entries. Default: {}",
                tmp.size(), def.key());
    }
}
