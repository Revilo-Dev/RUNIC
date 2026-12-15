package net.revilodev.runic.util;

import com.google.gson.JsonElement;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

public abstract class JsonReloadListener extends SimplePreparableReloadListener<Map<Identifier, JsonElement>> {
    private final FileToIdConverter lister;

    protected JsonReloadListener(String folder) {
        this.lister = FileToIdConverter.json(folder);
    }

    @Override
    protected Map<Identifier, JsonElement> prepare(ResourceManager manager, ProfilerFiller profiler) {
        Map<Identifier, JsonElement> result = new HashMap<>();
        for (Map.Entry<Identifier, Resource> entry : lister.listMatchingResources(manager).entrySet()) {
            try (Reader reader = entry.getValue().openAsReader()) {
                result.put(lister.fileToId(entry.getKey()), StrictJsonParser.parse(reader));
            } catch (IOException | com.google.gson.JsonParseException exception) {
                net.revilodev.runic.RunicMod.LOGGER.error("Couldn't parse JSON resource {}", entry.getKey(), exception);
            }
        }
        return result;
    }
}
