package net.revilodev.runic.runes;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.revilodev.runic.RunicMod;

@EventBusSubscriber(modid = RunicMod.MOD_ID)
public final class RuneSlotReloadListenerRegistrar {
    @SubscribeEvent
    public static void onAddReloadListeners(AddServerReloadListenersEvent e) {
        e.addListener(Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "rune_slots"), new RuneSlotCapacityData());
    }
}
