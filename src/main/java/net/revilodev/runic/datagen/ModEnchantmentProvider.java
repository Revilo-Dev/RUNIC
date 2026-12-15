package net.revilodev.runic.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.stat.RuneStatType;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class ModEnchantmentProvider implements DataProvider {
    private final PackOutput.PathProvider enchantmentsPath;

    public ModEnchantmentProvider(PackOutput output) {
        this.enchantmentsPath = output.createPathProvider(PackOutput.Target.DATA_PACK, "enchantment");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        List<CompletableFuture<?>> writes = new ArrayList<>();
        for (RuneStatType stat : RuneStatType.values()) {
            if (stat == RuneStatType.BLOCK_CHANCE) {
                continue;
            }
            JsonObject enchantment = new JsonObject();
            JsonObject description = new JsonObject();
            description.addProperty("translate", "enchantment.runic.stat." + stat.id());
            enchantment.add("description", description);
            JsonArray supportedItems = new JsonArray();
            supportedItems.add(RunicMod.MOD_ID + ":blank_etching");
            enchantment.add("supported_items", supportedItems);
            JsonArray primaryItems = new JsonArray();
            primaryItems.add(RunicMod.MOD_ID + ":blank_etching");
            enchantment.add("primary_items", primaryItems);
            enchantment.addProperty("weight", 10);
            enchantment.addProperty("max_level", 1);
            JsonObject minCost = new JsonObject();
            minCost.addProperty("base", 1);
            minCost.addProperty("per_level_above_first", 0);
            enchantment.add("min_cost", minCost);
            JsonObject maxCost = new JsonObject();
            maxCost.addProperty("base", 50);
            maxCost.addProperty("per_level_above_first", 0);
            enchantment.add("max_cost", maxCost);
            enchantment.addProperty("anvil_cost", 1);
            enchantment.add("slots", new JsonArray());

            Path file = enchantmentsPath.json(Identifier.fromNamespaceAndPath(
                    RunicMod.MOD_ID, "stat/" + stat.id()));
            writes.add(DataProvider.saveStable(output, enchantment, file));
        }
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "RUNIC enchantments";
    }
}
