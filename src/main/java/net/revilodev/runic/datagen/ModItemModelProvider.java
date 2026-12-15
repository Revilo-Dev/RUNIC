package net.revilodev.runic.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.item.RuneModelMappings;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class ModItemModelProvider implements DataProvider {
    private final PackOutput.PathProvider modelsPath;
    private final PackOutput.PathProvider itemsPath;

    public ModItemModelProvider(PackOutput output) {
        this.modelsPath = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "models");
        this.itemsPath = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "items");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        List<CompletableFuture<?>> writes = new ArrayList<>();

        for (String item : List.of(
                "blank_inscription",
                "expansion_rune",
                "repair_rune",
                "upgrade_rune",
                "nullification_rune",
                "reroll_inscription",
                "wild_inscription",
                "cursed_inscription",
                "extraction_inscription"
        )) {
            write(writes, output, "item/" + item, generatedTexture("item/" + item));
            writeItemDefinition(writes, output, item, "item/" + item);
        }

        for (String[] item : List.of(
                new String[]{"blank_etching", "item/blank_etching"},
                new String[]{"resonance_inscription", "item/inscriptions/resonance-inscription"},
                new String[]{"purification_inscription", "item/inscriptions/purification-inscription"},
                new String[]{"stabilization_inscription", "item/inscriptions/stabilisation-inscription"},
                new String[]{"tempering_inscription", "item/inscriptions/tempering-inscription"},
                new String[]{"relic_socket_inscription", "item/inscriptions/relic-inscription"},
                new String[]{"dissonant_inscription", "item/inscriptions/dissonant-inscription"},
                new String[]{"dragon_heart", "item/relic/dragon-heart"},
                new String[]{"elder_guardians_eye", "item/relic/elder-gardian-eye"},
                new String[]{"wither_charge", "item/relic/wither-charge"},
                new String[]{"wardens_soul", "item/relic/warden-soul"}
        )) {
            write(writes, output, "item/" + item[0], generatedTexture(item[1]));
            writeItemDefinition(writes, output, item[0], "item/" + item[0]);
        }

        writeLayeredSet(writes, output, "enhanced_rune", "item/rune_base", "rune");
        writeLayeredSet(writes, output, "etching", "item/etching_base", "etching");
        writeItemDefinition(writes, output, "artisans_workbench", "item/artisans_workbench");
        writeItemDefinition(writes, output, "etching_table", "item/etching_table");

        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    private void writeLayeredSet(List<CompletableFuture<?>> writes, CachedOutput output,
                                 String itemModelName, String baseTexture, String folderName) {
        for (RuneModelMappings.ModelDef def : RuneModelMappings.modelDefs()) {
            String modelPath = "item/" + folderName + "/" + def.subPath();
            JsonObject model = generatedTexture(baseTexture);
            model.getAsJsonObject("textures").addProperty("layer1", texture(iconTextureFor(def.subPath())));
            write(writes, output, modelPath, model);
        }

        JsonObject base = generatedTexture(baseTexture);
        JsonArray overrides = new JsonArray();
        for (RuneModelMappings.ModelDef def : RuneModelMappings.modelDefs()) {
            JsonObject override = new JsonObject();
            override.addProperty("model", texture("item/" + folderName + "/" + def.subPath()));
            JsonObject predicate = new JsonObject();
            predicate.addProperty("runic:rune_model", def.predicateValue());
            override.add("predicate", predicate);
            overrides.add(override);
        }
        base.add("overrides", overrides);
        write(writes, output, "item/" + itemModelName, base);

        JsonObject rangeDispatch = new JsonObject();
        rangeDispatch.addProperty("type", "minecraft:range_dispatch");
        rangeDispatch.addProperty("property", texture("rune_model"));
        JsonArray entries = new JsonArray();
        for (RuneModelMappings.ModelDef def : RuneModelMappings.modelDefs()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("threshold", def.predicateValue());
            entry.add("model", modelReference("item/" + folderName + "/" + def.subPath()));
            entries.add(entry);
        }
        rangeDispatch.add("entries", entries);
        rangeDispatch.add("fallback", modelReference("item/" + itemModelName));

        JsonObject definition = new JsonObject();
        definition.add("model", rangeDispatch);
        writeItem(writes, output, itemModelName, definition);
    }

    private static JsonObject generatedTexture(String texture) {
        JsonObject model = new JsonObject();
        model.addProperty("parent", "minecraft:item/generated");
        JsonObject textures = new JsonObject();
        textures.addProperty("layer0", texture(texture));
        model.add("textures", textures);
        return model;
    }

    private static String iconTextureFor(String subPath) {
        return switch (subPath) {
            case "mythic" -> "item/inscriptions/mythic-inscription";
            case "synergy" -> "item/inscriptions/synergy-inscription";
            default -> "item/icons/" + subPath;
        };
    }

    private static String texture(String path) {
        return RunicMod.MOD_ID + ":" + path;
    }

    private static JsonObject modelReference(String model) {
        JsonObject reference = new JsonObject();
        reference.addProperty("type", "minecraft:model");
        reference.addProperty("model", texture(model));
        return reference;
    }

    private void writeItemDefinition(List<CompletableFuture<?>> writes, CachedOutput output,
                                     String item, String model) {
        JsonObject definition = new JsonObject();
        definition.add("model", modelReference(model));
        writeItem(writes, output, item, definition);
    }

    private void writeItem(List<CompletableFuture<?>> writes, CachedOutput output,
                           String path, JsonObject definition) {
        Path file = itemsPath.json(Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, path));
        writes.add(DataProvider.saveStable(output, definition, file));
    }

    private void write(List<CompletableFuture<?>> writes, CachedOutput output, String path, JsonObject model) {
        Path file = modelsPath.json(Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, path));
        writes.add(DataProvider.saveStable(output, model, file));
    }

    @Override
    public String getName() {
        return "RUNIC item models";
    }
}
