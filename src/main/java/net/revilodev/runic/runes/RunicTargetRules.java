package net.revilodev.runic.runes;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.revilodev.runic.RunicMod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class RunicTargetRules extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().setLenient().create();
    private static volatile List<RunicTargetDefinition> definitions = List.of();

    public RunicTargetRules() {
        super(GSON, "runic_targets");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> objects,
                         ResourceManager manager,
                         ProfilerFiller profiler) {
        List<RunicTargetDefinition> next = new ArrayList<>();
        objects.forEach((id, element) -> RunicTargetDefinition.CODEC.parse(JsonOps.INSTANCE, element)
                .resultOrPartial(error -> RunicMod.LOGGER.warn("Invalid runic target rule {}: {}", id, error))
                .ifPresent(next::add));
        definitions = List.copyOf(next);
    }

    public static boolean hasRules(String category) {
        return definitions.stream().anyMatch(rule -> rule.category().equals(category));
    }

    public static boolean matches(ItemStack stack, String category) {
        boolean matched = false;
        for (RunicTargetDefinition definition : definitions) {
            if (!definition.category().equals(category)) continue;
            boolean selected = definition.items().stream().anyMatch(id -> BuiltInRegistries.ITEM.get(id) == stack.getItem())
                    || definition.tags().stream().anyMatch(id -> stack.is(TagKey.create(Registries.ITEM, id)));
            if (selected) matched = definition.include();
        }
        return matched;
    }
}
