package net.revilodev.runic.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.compat.RunicCompat;
import net.revilodev.runic.item.ModItems;
import net.revilodev.runic.item.custom.EtchingItem;
import net.revilodev.runic.item.custom.RuneItem;
import net.revilodev.runic.mythic.MythicRuneRegistry;
import net.revilodev.runic.relic.RelicRegistry;
import net.revilodev.runic.runes.UniqueRuneSources;
import net.revilodev.runic.recipe.EtchingTableRecipe;
import net.revilodev.runic.recipe.ModRecipeTypes;
import net.revilodev.runic.screen.custom.ArtisansWorkbenchScreen;
import net.revilodev.runic.stat.RuneStatType;

import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public final class RunicJeiPlugin implements IModPlugin {
    private static final Identifier UID =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new EtchingTableCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            registration.addRecipes(EtchingTableCategory.TYPE, List.of());
        }

        registerRuneInfo(registration);
        registerRelicInfo(registration);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(net.minecraft.world.item.Items.ENCHANTING_TABLE), EtchingTableCategory.TYPE);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        // The workbench owns the entire interaction flow, so do not render JEI beside it.
        registration.addGuiScreenHandler(ArtisansWorkbenchScreen.class, screen -> null);
    }

    @Override
    public void registerExtraIngredients(IExtraIngredientRegistration registration) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        HolderLookup.RegistryLookup<Enchantment> registry = mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        List<ItemStack> extra = new ArrayList<>();
        extra.addAll(buildRuneStacks(registry));
        extra.addAll(buildEtchingStacks(registry));

        registration.addExtraItemStacks(extra);
    }


    private static void registerRuneInfo(IRecipeRegistration registration) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        HolderLookup.RegistryLookup<Enchantment> registry = mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        for (RuneStatType type : RuneStatType.values()) {
            if (!RunicCompat.isStatAvailable(type)) continue;
            ItemStack stack = RuneItem.createStatRune(RandomSource.create(), type);
            if (stack.isEmpty()) continue;

            String key = "tooltip.runic.stat_desc." + type.id();
            registration.addIngredientInfo(
                    List.of(stack),
                    VanillaTypes.ITEM_STACK,
                    Component.translatable(key)
            );
        }

        for (Identifier id : RuneItem.allowedEffectIds()) {
            ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT, id);
            Holder<Enchantment> holder = registry.get(key).orElse(null);
            if (holder == null) continue;

            ItemStack stack = RuneItem.createEffectRune(holder);
            if (stack.isEmpty()) continue;

            String descKey = "tooltip.runic." + id.getPath();
            Component desc = net.minecraft.locale.Language.getInstance().has(descKey)
                    ? Component.translatable(descKey)
                    : Component.literal("Applies " + holder.value().description().getString() + ".");

            registration.addIngredientInfo(
                    List.of(stack),
                    VanillaTypes.ITEM_STACK,
                    desc
            );
        }

        for (Identifier id : MythicRuneRegistry.ids()) {
            ItemStack stack = RuneItem.createMythicRune(id);
            if (!stack.isEmpty()) {
                registration.addIngredientInfo(
                        List.of(stack),
                        VanillaTypes.ITEM_STACK,
                        Component.translatable("tooltip.runic.mythic_desc." + id.getPath().substring("mythic/".length()))
                );
            }
        }
    }

    // registers relic info
    private static void registerRelicInfo(IRecipeRegistration registration) {
        List<ItemStack> relics = List.of(
                new ItemStack(ModItems.DRAGON_HEART.get()),
                new ItemStack(ModItems.ELDER_GUARDIANS_EYE.get()),
                new ItemStack(ModItems.WITHER_CHARGE.get()),
                new ItemStack(ModItems.WARDENS_SOUL.get())
        );

        for (ItemStack stack : relics) {
            Identifier relicId = RelicRegistry.relicItemId(stack);
            if (relicId == null) continue;

            List<Component> lines = new ArrayList<>();
            RelicRegistry.appendRelicItemTooltip(relicId, lines, true);
            registration.addIngredientInfo(List.of(stack), VanillaTypes.ITEM_STACK, lines.toArray(Component[]::new));
        }
    }


    private static List<ItemStack> buildRuneStacks(HolderLookup.RegistryLookup<Enchantment> registry) {
        List<ItemStack> out = new ArrayList<>();

        for (RuneStatType type : RuneStatType.values()) {
            if (!RunicCompat.isStatAvailable(type)) continue;
            ItemStack stack = RuneItem.createStatRune(RandomSource.create(), type);
            if (!stack.isEmpty()) out.add(stack);
        }

        for (Identifier id : RuneItem.allowedEffectIds()) {
            ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT, id);
            Holder<Enchantment> holder = registry.get(key).orElse(null);
            if (holder == null) continue;

            ItemStack stack = RuneItem.createEffectRune(holder);
            if (!stack.isEmpty()) out.add(stack);
        }

        for (Identifier id : MythicRuneRegistry.ids()) {
            ItemStack stack = RuneItem.createMythicRune(id);
            if (!stack.isEmpty()) out.add(stack);
        }

        return out;
    }

    // builds etching stacks
    private static List<ItemStack> buildEtchingStacks(HolderLookup.RegistryLookup<Enchantment> registry) {
        List<ItemStack> out = new ArrayList<>();

        for (RuneStatType type : RuneStatType.values()) {
            if (!RunicCompat.isStatAvailable(type)) continue;
            if (UniqueRuneSources.isUniqueEtchingStat(type)) continue;
            ItemStack stack = EtchingItem.createStatEtching(RandomSource.create(), type);
            if (!stack.isEmpty()) out.add(stack);
        }

        for (Identifier id : RuneItem.allowedEffectIds()) {
            if (UniqueRuneSources.isUniqueEtchingEffect(id)) continue;
            ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT, id);
            Holder<Enchantment> holder = registry.get(key).orElse(null);
            if (holder == null) continue;

            ItemStack stack = EtchingItem.createEffectEtching(holder);
            if (!stack.isEmpty()) out.add(stack);
        }

        return out;
    }
}
