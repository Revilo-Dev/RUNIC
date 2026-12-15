package net.revilodev.runic.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.revilodev.runic.RunicConfig;
import net.revilodev.runic.compat.RunicCompat;
import net.revilodev.runic.event.EnchantBlacklist;
import net.revilodev.runic.item.custom.EtchingItem;
import net.revilodev.runic.item.custom.RuneItem;
import net.revilodev.runic.mythic.MythicRuneRegistry;
import net.revilodev.runic.stat.RuneStatType;
import net.revilodev.runic.stat.RuneStats;

import java.util.Optional;



public final class EtchingTableRecipe implements Recipe<EtchingTableInput> {
    private static final ResourceKey<Registry<Enchantment>> ENCHANTMENT_REGISTRY =
            ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath("minecraft", "enchantment"));

    public static final MapCodec<EtchingTableRecipe> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Ingredient.CODEC.fieldOf("base").forGetter(EtchingTableRecipe::base),
            Ingredient.CODEC.fieldOf("material").forGetter(EtchingTableRecipe::material),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(EtchingTableRecipe::result),
            RuneStatType.CODEC.optionalFieldOf("stat").forGetter(EtchingTableRecipe::stat),
            Identifier.CODEC.optionalFieldOf("effect").forGetter(EtchingTableRecipe::effect),
            Identifier.CODEC.optionalFieldOf("mythic").forGetter(EtchingTableRecipe::mythic)
    ).apply(inst, EtchingTableRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, EtchingTableRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, EtchingTableRecipe::base,
            Ingredient.CONTENTS_STREAM_CODEC, EtchingTableRecipe::material,
            ItemStackTemplate.STREAM_CODEC, EtchingTableRecipe::result,
            net.minecraft.network.codec.ByteBufCodecs.optional(RuneStatType.STREAM_CODEC), EtchingTableRecipe::stat,
            net.minecraft.network.codec.ByteBufCodecs.optional(Identifier.STREAM_CODEC), EtchingTableRecipe::effect,
            net.minecraft.network.codec.ByteBufCodecs.optional(Identifier.STREAM_CODEC), EtchingTableRecipe::mythic,
            EtchingTableRecipe::new
    );

    private final Ingredient base;
    private final Ingredient material;
    private final ItemStackTemplate result;
    private final Optional<RuneStatType> stat;
    private final Optional<Identifier> effect;
    private final Optional<Identifier> mythic;

    public EtchingTableRecipe(Ingredient base, Ingredient material, ItemStackTemplate result, Optional<RuneStatType> stat, Optional<Identifier> effect, Optional<Identifier> mythic) {
        this.base = base;
        this.material = material;
        this.result = result;
        this.stat = stat;
        this.effect = effect;
        this.mythic = mythic;
    }

    public Ingredient base() {
        return base;
    }

    public Ingredient material() {
        return material;
    }

    public ItemStackTemplate result() {
        return result;
    }

    public Optional<RuneStatType> stat() {
        return stat;
    }

    public Optional<Identifier> effect() {
        return effect;
    }

    public Optional<Identifier> mythic() {
        return mythic;
    }

    @Override
    public boolean matches(EtchingTableInput input, net.minecraft.world.level.Level level) {
        if (RunicConfig.disableInscriptionCrafting() && isInscriptionRecipe()) return false;
        if (stat.map(EnchantBlacklist::isStatBlacklisted).orElse(false)) return false;
        if (stat.map(s -> !RunicCompat.isStatAvailable(s)).orElse(false)) return false;
        if (effect.map(EnchantBlacklist::isBlacklisted).orElse(false)) return false;
        if (!base.test(input.base())) return false;

        if (!material.test(input.material())) return false;

        if (effect.isPresent() && stackHasAnyEnchantment(input.material())) {
            return stackHasEnchantmentId(input.material(), effect.get());
        }

        return true;
    }

    @Override
    public ItemStack assemble(EtchingTableInput input) {
        if (RunicConfig.disableInscriptionCrafting() && isInscriptionRecipe()) {
            return ItemStack.EMPTY;
        }
        if (stat.map(EnchantBlacklist::isStatBlacklisted).orElse(false)) {
            return ItemStack.EMPTY;
        }
        if (stat.map(s -> !RunicCompat.isStatAvailable(s)).orElse(false)) {
            return ItemStack.EMPTY;
        }
        if (effect.map(EnchantBlacklist::isBlacklisted).orElse(false)) {
            return ItemStack.EMPTY;
        }
        if (mythic.isPresent() && !MythicRuneRegistry.isKnown(mythic.get())) {
            return ItemStack.EMPTY;
        }
        ItemStack out = result.create();

        if (stat.isPresent()) {
            RuneStats.set(out, RuneStats.singleUnrolled(stat.get()));
        }

        if (effect.isPresent()) {
            Holder<Enchantment> ench = enchantmentHolderOrNull(effect.get());
            if (ench != null && EtchingItem.isEffectEnchantment(ench)) {
                EtchingItem.setStoredEnchantment(out, ench, RuneItem.forcedEtchingEffectLevel(ench));
            }
        }

        mythic.ifPresent(id -> MythicRuneRegistry.setItemRuneId(out, id));

        return out;
    }

    private boolean isInscriptionRecipe() {
        return base.test(new ItemStack(net.revilodev.runic.item.ModItems.BLANK_INSCRIPTION.get()));
    }

    private static boolean stackHasAnyEnchantment(ItemStack stack) {
        ItemEnchantments stored = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!stored.isEmpty()) return true;

        ItemEnchantments direct = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        return !direct.isEmpty();
    }

    private static boolean stackHasEnchantmentId(ItemStack stack, Identifier id) {
        ItemEnchantments stored = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!stored.isEmpty()) {
            for (Holder<Enchantment> h : stored.keySet()) {
                if (holderIdEquals(h, id)) return true;
            }
        }

        ItemEnchantments direct = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!direct.isEmpty()) {
            for (Holder<Enchantment> h : direct.keySet()) {
                if (holderIdEquals(h, id)) return true;
            }
        }

        return false;
    }

    private static boolean holderIdEquals(Holder<Enchantment> h, Identifier id) {
        return h.unwrapKey().map(k -> k.identifier().equals(id)).orElse(false);
    }

    private static Holder<Enchantment> enchantmentHolderOrNull(Identifier id) {
        ResourceKey<Enchantment> key = ResourceKey.create(ENCHANTMENT_REGISTRY, id);
        return null;
    }

    @Override
    public RecipeSerializer<EtchingTableRecipe> getSerializer() {
        return ModRecipeSerializers.ETCHING_TABLE.get();
    }

    @Override
    public RecipeType<EtchingTableRecipe> getType() {
        return ModRecipeTypes.ETCHING_TABLE.get();
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public net.minecraft.world.item.crafting.PlacementInfo placementInfo() {
        return net.minecraft.world.item.crafting.PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public net.minecraft.world.item.crafting.RecipeBookCategory recipeBookCategory() {
        return new net.minecraft.world.item.crafting.RecipeBookCategory();
    }
}
