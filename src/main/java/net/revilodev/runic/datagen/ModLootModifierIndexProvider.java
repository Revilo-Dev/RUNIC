package net.revilodev.runic.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

public final class ModLootModifierIndexProvider implements DataProvider {
    private final Path outputPath;

    public ModLootModifierIndexProvider(PackOutput output) {
        this.outputPath = output.createPathProvider(PackOutput.Target.DATA_PACK, "loot_modifiers")
                .json(Identifier.fromNamespaceAndPath("neoforge", "global_loot_modifiers"));
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        JsonObject index = new JsonObject();
        JsonArray entries = new JsonArray();
        entries.add("runic:remove_enchanted_books");
        entries.add("runic:runic_structure_loot_injector");
        index.add("entries", entries);
        index.addProperty("replace", false);
        return DataProvider.saveStable(output, index, outputPath);
    }

    @Override
    public String getName() {
        return "RUNIC global loot modifier index";
    }
}
