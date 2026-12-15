package net.revilodev.runic.client;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.item.ModItems;
import net.revilodev.runic.item.RuneModelMappings;
import net.revilodev.runic.item.custom.RuneItem;
import net.revilodev.runic.mythic.MythicRuneRegistry;
import net.revilodev.runic.stat.RuneStatType;
import net.revilodev.runic.stat.RuneStats;


public final class RunicClientModels {

    private RunicClientModels() {}

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, path);
    }

    public static void registerRangeProperties(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(id("rune_model"), RuneModelProperty.CODEC);
    }

    private static float runeModel(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
        if (stack.isEmpty()) return 0.0F;

        Identifier synId = RuneItem.getItemSynergyId(stack);
        if (synId != null) {
            return RuneModelMappings.predicateForSynergy(synId);
        }

        Identifier mythicId = MythicRuneRegistry.getItemRuneId(stack);
        if (mythicId != null) {
            return RuneModelMappings.predicateForMythic(mythicId);
        }

        RuneStats stats = RuneStats.get(stack);
        if (stats != null && !stats.isEmpty()) {
            RuneStatType type = stats.view().keySet().iterator().next();
            return RuneModelMappings.predicateForStat(type);
        }

        ItemEnchantments ench = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (ench.isEmpty()) ench = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (ench.isEmpty()) return 0.0F;

        Holder<Enchantment> enchant = ench.keySet().iterator().next();
        Identifier rl = enchant.unwrapKey().map(k -> k.identifier()).orElse(null);
        if (rl == null) return 0.0F;

        return RuneModelMappings.predicateForEnchant(rl);
    }

    private record RuneModelProperty() implements RangeSelectItemModelProperty {
        private static final MapCodec<RuneModelProperty> CODEC = MapCodec.unit(new RuneModelProperty());

        @Override
        public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
            return runeModel(stack, level, owner, seed);
        }

        @Override
        public MapCodec<RuneModelProperty> type() {
            return CODEC;
        }
    }
}
