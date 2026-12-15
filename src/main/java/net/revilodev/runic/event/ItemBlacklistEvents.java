package net.revilodev.runic.event;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.revilodev.runic.RunicMod;

@EventBusSubscriber(modid = RunicMod.MOD_ID, value = Dist.CLIENT)
public final class ItemBlacklistEvents {
    private ItemBlacklistEvents() {}

    @SubscribeEvent
    public static void onBuildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (Minecraft.getInstance().level == null) return;

        var enchReg = Minecraft.getInstance()
                .level
                .registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT);

        enchReg.listElements().forEach(holder -> {
            Enchantment ench = holder.value();
            for (int lvl = ench.getMinLevel(); lvl <= ench.getMaxLevel(); lvl++) {
                ItemStack book =
                        new ItemStack(Items.ENCHANTED_BOOK);
                ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
                enchantments.set(holder, lvl);
                book.set(DataComponents.STORED_ENCHANTMENTS, enchantments.toImmutable());
                event.remove(book, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            }
        });
    }
}
