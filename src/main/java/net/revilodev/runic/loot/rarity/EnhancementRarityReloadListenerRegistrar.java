package net.revilodev.runic.loot.rarity;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.revilodev.runic.RunicMod;

@EventBusSubscriber(modid = RunicMod.MOD_ID)
public final class EnhancementRarityReloadListenerRegistrar {
    private EnhancementRarityReloadListenerRegistrar() {
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddServerReloadListenersEvent e) {
        e.addListener(Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "enhancement_rarity"), new EnhancementRarityData());
    }
}
