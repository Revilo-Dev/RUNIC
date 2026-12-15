package net.revilodev.runic.datagen;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.core.registries.MultiRegistryBootstrap;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.item.ModItems;
import net.revilodev.runic.mythic.MythicRuneRegistry;
import net.revilodev.runic.recipe.EtchingTableRecipe;
import net.revilodev.runic.runes.UniqueRuneSources;
import net.revilodev.runic.stat.RuneStatType;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class ModRecipeProvider extends RecipeProvider {
    private static final EnumMap<RuneStatType, ItemLike> STAT_MATERIALS = new EnumMap<>(RuneStatType.class);

    static {
        STAT_MATERIALS.put(RuneStatType.ATTACK_SPEED, Items.SUGAR);
        STAT_MATERIALS.put(RuneStatType.ATTACK_DAMAGE, Items.DIAMOND);
        STAT_MATERIALS.put(RuneStatType.ATTACK_RANGE, Items.SPYGLASS);
        STAT_MATERIALS.put(RuneStatType.MOVEMENT_SPEED, Items.RABBIT_FOOT);
        STAT_MATERIALS.put(RuneStatType.SWEEPING_RANGE, Items.FEATHER);
        STAT_MATERIALS.put(RuneStatType.DURABILITY, Items.OBSIDIAN);
        STAT_MATERIALS.put(RuneStatType.RESISTANCE, Items.IRON_INGOT);
        STAT_MATERIALS.put(RuneStatType.FIRE_RESISTANCE, Items.MAGMA_CREAM);
        STAT_MATERIALS.put(RuneStatType.BLAST_RESISTANCE, Items.GUNPOWDER);
        STAT_MATERIALS.put(RuneStatType.PROJECTILE_RESISTANCE, Items.SHIELD);
        STAT_MATERIALS.put(RuneStatType.KNOCKBACK_RESISTANCE, Items.SLIME_BALL);
        STAT_MATERIALS.put(RuneStatType.MINING_SPEED, Items.REDSTONE);
        STAT_MATERIALS.put(RuneStatType.UNDEAD_DAMAGE, Items.ROTTEN_FLESH);
        STAT_MATERIALS.put(RuneStatType.NETHER_DAMAGE, Items.BLAZE_ROD);
        STAT_MATERIALS.put(RuneStatType.HEALTH, Items.GOLDEN_APPLE);
        STAT_MATERIALS.put(RuneStatType.STUN_CHANCE, Items.AMETHYST_SHARD);
        STAT_MATERIALS.put(RuneStatType.FLAME_CHANCE, Items.BLAZE_POWDER);
        STAT_MATERIALS.put(RuneStatType.BLEEDING_CHANCE, Items.SWEET_BERRIES);
        STAT_MATERIALS.put(RuneStatType.SHOCKING_CHANCE, Items.COPPER_INGOT);
        STAT_MATERIALS.put(RuneStatType.POISON_CHANCE, Items.SPIDER_EYE);
        STAT_MATERIALS.put(RuneStatType.WITHERING_CHANCE, Items.WITHER_ROSE);
        STAT_MATERIALS.put(RuneStatType.WEAKENING_CHANCE, Items.FERMENTED_SPIDER_EYE);
        STAT_MATERIALS.put(RuneStatType.DRAW_SPEED, Items.STRING);
        STAT_MATERIALS.put(RuneStatType.TOUGHNESS, Items.NETHERITE_SCRAP);
        STAT_MATERIALS.put(RuneStatType.FREEZING_CHANCE, Items.PACKED_ICE);
        STAT_MATERIALS.put(RuneStatType.LEECHING_CHANCE, Items.HONEY_BOTTLE);
        STAT_MATERIALS.put(RuneStatType.FANGS, Items.EVOKER_SPAWN_EGG);
        STAT_MATERIALS.put(RuneStatType.STONE, Items.TUFF);
        STAT_MATERIALS.put(RuneStatType.AEGIS, Items.TOTEM_OF_UNDYING);
        STAT_MATERIALS.put(RuneStatType.BLOCK_CHANCE, Items.SHIELD);
        STAT_MATERIALS.put(RuneStatType.JUMP_HEIGHT, Items.SLIME_BLOCK);
        STAT_MATERIALS.put(RuneStatType.POWER, Items.NETHER_STAR);
        STAT_MATERIALS.put(RuneStatType.ABILITY_POWER, Items.EXPERIENCE_BOTTLE);
    }

    private static final List<Identifier> EFFECTS = List.of(
            Identifier.fromNamespaceAndPath("aether", "renewal"),

            Identifier.fromNamespaceAndPath("combat_roll", "acrobat"),
            Identifier.fromNamespaceAndPath("combat_roll", "longfooted"),
            Identifier.fromNamespaceAndPath("combat_roll", "multi_roll"),

            Identifier.fromNamespaceAndPath("create", "capacity"),
            Identifier.fromNamespaceAndPath("create", "potato_recovery"),

            Identifier.fromNamespaceAndPath("deeperdarker", "discharge"),
            Identifier.fromNamespaceAndPath("deeperdarker", "sculk_smite"),

            Identifier.fromNamespaceAndPath("dungeons_arise", "discharge"),
            Identifier.fromNamespaceAndPath("dungeons_arise", "ensnaring"),
            Identifier.fromNamespaceAndPath("dungeons_arise", "lolths_curse"),
            Identifier.fromNamespaceAndPath("dungeons_arise", "purification"),
            Identifier.fromNamespaceAndPath("dungeons_arise", "voltaic_shot"),

            Identifier.fromNamespaceAndPath("expanded_combat", "blocking"),
            Identifier.fromNamespaceAndPath("expanded_combat", "ground_slam"),

            Identifier.fromNamespaceAndPath("farmersdelight", "backstabbing"),

            Identifier.fromNamespaceAndPath("mysticalagriculture", "mystical_enlightenment"),
            

            Identifier.fromNamespaceAndPath("supplementaries", "stasis"),

            Identifier.fromNamespaceAndPath("twilightforest", "chill_aura"),
            Identifier.fromNamespaceAndPath("twilightforest", "destruction"),

            Identifier.withDefaultNamespace("aqua_affinity"),
            Identifier.withDefaultNamespace("depth_strider"),
            Identifier.withDefaultNamespace("feather_falling"),

            Identifier.withDefaultNamespace("binding_curse"),
            Identifier.withDefaultNamespace("breach"),
            Identifier.withDefaultNamespace("channeling"),
            Identifier.withDefaultNamespace("density"),
            Identifier.withDefaultNamespace("flame"),
            Identifier.withDefaultNamespace("impaling"),
            Identifier.withDefaultNamespace("infinity"),
            Identifier.withDefaultNamespace("looting"),
            Identifier.withDefaultNamespace("luck_of_the_sea"),
            Identifier.withDefaultNamespace("multishot"),
            Identifier.withDefaultNamespace("respiration"),
            Identifier.withDefaultNamespace("riptide"),
            Identifier.withDefaultNamespace("fortune"),
            Identifier.withDefaultNamespace("frost_walker"),
            Identifier.withDefaultNamespace("loyalty"),
            Identifier.withDefaultNamespace("lure"),
            Identifier.withDefaultNamespace("mending"),
            Identifier.withDefaultNamespace("piercing"),
            Identifier.withDefaultNamespace("punch"),
            Identifier.withDefaultNamespace("silk_touch"),
            Identifier.withDefaultNamespace("soul_speed"),
            Identifier.withDefaultNamespace("swift_sneak"),
            Identifier.withDefaultNamespace("thorns"),
            Identifier.withDefaultNamespace("vanishing_curse"),
            Identifier.withDefaultNamespace("wind_burst")
    );

    private static final Map<Identifier, ItemLike> EFFECT_MATERIALS = new LinkedHashMap<>();

    static {
        put("aether", "renewal", Items.GHAST_TEAR);

        put("combat_roll", "acrobat", Items.RABBIT_FOOT);
        put("combat_roll", "longfooted", Items.LEATHER_BOOTS);
        put("combat_roll", "multi_roll", Items.FEATHER);

        put("create", "capacity", Items.BARREL);
        put("create", "potato_recovery", Items.POTATO);

        put("deeperdarker", "discharge", Items.ECHO_SHARD);
        put("deeperdarker", "sculk_smite", Items.SCULK_SHRIEKER);

        put("dungeons_arise", "discharge", Items.LIGHTNING_ROD.weathering().unaffected());
        put("dungeons_arise", "ensnaring", Items.COBWEB);
        put("dungeons_arise", "lolths_curse", Items.SPIDER_EYE);
        put("dungeons_arise", "purification", Items.MILK_BUCKET);
        put("dungeons_arise", "voltaic_shot", Items.COPPER_INGOT);

        put("expanded_combat", "blocking", Items.SHIELD);
        put("expanded_combat", "ground_slam", Items.ANVIL);

        put("farmersdelight", "backstabbing", Items.IRON_SWORD);

        put("mysticalagriculture", "mystical_enlightenment", Items.EXPERIENCE_BOTTLE);
        

        put("supplementaries", "stasis", Items.CLOCK);

        put("twilightforest", "chill_aura", Items.PACKED_ICE);
        put("twilightforest", "destruction", Items.TNT);

        putVanilla("aqua_affinity", Items.PRISMARINE_CRYSTALS);
        putVanilla("depth_strider", Items.PRISMARINE_SHARD);
        putVanilla("feather_falling", Items.FEATHER);

        putVanilla("binding_curse", Items.IRON_CHAIN);
        putVanilla("breach", Items.IRON_PICKAXE);
        putVanilla("channeling", Items.TRIDENT);
        putVanilla("density", Items.IRON_BLOCK);
        putVanilla("flame", Items.FLINT_AND_STEEL);
        putVanilla("impaling", Items.PRISMARINE_SHARD);
        putVanilla("infinity", Items.ARROW);
        putVanilla("looting", Items.GOLD_INGOT);
        putVanilla("luck_of_the_sea", Items.NAUTILUS_SHELL);
        putVanilla("multishot", Items.CROSSBOW);
        putVanilla("respiration", Items.PUFFERFISH);
        putVanilla("riptide", Items.HEART_OF_THE_SEA);
        putVanilla("fortune", Items.EMERALD);
        putVanilla("frost_walker", Items.PACKED_ICE);
        putVanilla("loyalty", Items.LEAD);
        putVanilla("lure", Items.FISHING_ROD);
        putVanilla("mending", Items.EXPERIENCE_BOTTLE);
        putVanilla("piercing", Items.SPECTRAL_ARROW);
        putVanilla("punch", Items.PISTON);
        putVanilla("silk_touch", Items.SHEARS);
        putVanilla("soul_speed", Items.SOUL_SOIL);
        putVanilla("swift_sneak", Items.ECHO_SHARD);
        putVanilla("thorns", Items.CACTUS);
        putVanilla("vanishing_curse", Items.ENDER_PEARL);
        putVanilla("wind_burst", Items.BREEZE_ROD);
    }

    private static void put(String ns, String path, ItemLike item) {
        EFFECT_MATERIALS.put(Identifier.fromNamespaceAndPath(ns, path), item);
    }

    private static void putVanilla(String path, ItemLike item) {
        EFFECT_MATERIALS.put(Identifier.withDefaultNamespace(path), item);
    }

    private static ItemLike effectMaterialOrThrow(Identifier effectId) {
        ItemLike item = EFFECT_MATERIALS.get(effectId);
        if (item == null) throw new IllegalStateException("Missing EFFECT_MATERIALS entry for: " + effectId);
        return item;
    }

    public ModRecipeProvider(BootstrapContext<net.minecraft.world.item.crafting.Recipe<?>> recipeOutput,
                             BootstrapContext<Advancement> advancementOutput) {
        super(recipeOutput, advancementOutput);
    }

    @Override
    protected void buildRecipes() {
        RecipeOutput output = this.output;
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.MISC, ModItems.BLANK_ETCHING.get())
                .pattern("SSS")
                .pattern("SLS")
                .pattern("SSS")
                .define('S', Items.STONE)
                .define('L', Items.LAPIS_LAZULI)
                .unlockedBy(getHasName(Items.LAPIS_LAZULI), has(Items.LAPIS_LAZULI))
                .save(output, ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "blank_etching")));

        ItemStackTemplate etchingResult = new ItemStackTemplate(ModItems.ETCHING, 1);

        Ingredient statBase = Ingredient.of(ModItems.BLANK_ETCHING.get());
        for (RuneStatType type : RuneStatType.values()) {
            if (UniqueRuneSources.isUniqueEtchingStat(type)) continue;
            ItemLike mat = STAT_MATERIALS.get(type);
            if (mat == null) throw new IllegalStateException("Missing STAT_MATERIALS for stat: " + type.id());

            Identifier id = Identifier.fromNamespaceAndPath(
                    RunicMod.MOD_ID,
                    "etching_table/stat/" + type.id()
            );

            EtchingTableRecipe recipe = new EtchingTableRecipe(
                    statBase,
                    Ingredient.of(mat),
                    etchingResult,
                    Optional.of(type),
                    Optional.empty(),
                    Optional.empty()
            );

            output.accept(ResourceKey.create(Registries.RECIPE, id), recipe, null);
        }

        Ingredient effectBase = Ingredient.of(ModItems.BLANK_ETCHING.get());

        for (Identifier effectId : EFFECTS) {
            if (UniqueRuneSources.isUniqueEtchingEffect(effectId)) continue;
            Identifier id = Identifier.fromNamespaceAndPath(
                    RunicMod.MOD_ID,
                    "etching_table/effect/" + effectId.getNamespace() + "/" + effectId.getPath()
            );

            EtchingTableRecipe recipe = new EtchingTableRecipe(
                    effectBase,
                    Ingredient.of(effectMaterialOrThrow(effectId)),
                    etchingResult,
                    Optional.empty(),
                    Optional.of(effectId),
                    Optional.empty()
            );

            String ns = effectId.getNamespace();
            if (!"minecraft".equals(ns) && !RunicMod.MOD_ID.equals(ns)) {
                output.withConditions(new ModLoadedCondition(ns)).accept(ResourceKey.create(Registries.RECIPE, id), recipe, null);
            } else {
                output.accept(ResourceKey.create(Registries.RECIPE, id), recipe, null);
            }
        }

        buildUtilityInscriptions(output);
        buildMythicRunes(output);
    }

    private void buildMythicRunes(RecipeOutput output) {
        Ingredient base = Ingredient.of(ModItems.BLANK_ETCHING.get());
        addMythic(output, base, Items.NETHERITE_SWORD, MythicRuneRegistry.RUIN);
        addMythic(output, base, Items.NETHER_STAR, MythicRuneRegistry.DOMINION);
        addMythic(output, base, Items.ROTTEN_FLESH, MythicRuneRegistry.HUNGER);
        addMythic(output, base, Items.ECHO_SHARD, MythicRuneRegistry.VOID);
        addMythic(output, base, Items.TOTEM_OF_UNDYING, MythicRuneRegistry.ASCENDANCE);
    }

    private void buildUtilityInscriptions(RecipeOutput output) {
        Ingredient base = Ingredient.of(ModItems.BLANK_INSCRIPTION.get());

        addUtility(output, "repair_rune", base, Items.IRON_BLOCK, ModItems.REPAIR_INSCRIPTION.get());
        addUtility(output, "expansion_rune", base, Items.DIAMOND_BLOCK, ModItems.EXPANSION_INSCRIPTION.get());
        addUtility(output, "nullification_rune", base, Items.AMETHYST_BLOCK, ModItems.NULLIFICATION_INSCRIPTION.get());
        addUtility(output, "upgrade_rune", base, Items.LAPIS_BLOCK, ModItems.UPGRADE_INSCRIPTION.get());
        addUtility(output, "reroll_inscription", base, Items.GOLD_BLOCK, ModItems.REROLL_INSCRIPTION.get());
        addUtility(output, "extraction_inscription", base, Items.EMERALD_BLOCK, ModItems.EXTRACTION_INSCRIPTION.get());
        addUtility(output, "purification_inscription", base, Items.SCULK_CATALYST, ModItems.PURIFICATION_INSCRIPTION.get());
        addUtility(output, "stabilization_inscription", base, Items.AMETHYST_SHARD, ModItems.STABILIZATION_INSCRIPTION.get());
        addUtility(output, "tempering_inscription", base, Items.IRON_BLOCK, ModItems.TEMPERING_INSCRIPTION.get());
        addUtility(output, "relic_socket_inscription", base, Items.ECHO_SHARD, ModItems.RELIC_SOCKET_INSCRIPTION.get());
    }

    // adds utility
    private static void addUtility(
            RecipeOutput output,
            String idPath,
            Ingredient base,
            ItemLike material,
            ItemLike resultItem
    ) {
        Identifier id = Identifier.fromNamespaceAndPath(
                RunicMod.MOD_ID,
                "etching_table/utility/" + idPath
        );

        EtchingTableRecipe recipe = new EtchingTableRecipe(
                base,
                Ingredient.of(material),
                new ItemStackTemplate(resultItem.asItem(), 1),
                Optional.empty(),
                Optional.empty(),
                Optional.empty()
        );

        output.accept(ResourceKey.create(Registries.RECIPE, id), recipe, null);
    }

    // adds mythic
    private static void addMythic(RecipeOutput output, Ingredient base, ItemLike material, Identifier mythicId) {
        Identifier id = Identifier.fromNamespaceAndPath(
                RunicMod.MOD_ID,
                "etching_table/mythic/" + mythicId.getPath().substring("mythic/".length())
        );

        EtchingTableRecipe recipe = new EtchingTableRecipe(
                base,
                Ingredient.of(material),
                new ItemStackTemplate(ModItems.ENHANCED_RUNE, 1),
                Optional.empty(),
                Optional.empty(),
                Optional.of(mythicId)
        );

        output.accept(ResourceKey.create(Registries.RECIPE, id), recipe, null);
    }

    public static MultiRegistryBootstrap create() {
        return RecipeProvider.asBootstrap(ModRecipeProvider::new);
    }
}
