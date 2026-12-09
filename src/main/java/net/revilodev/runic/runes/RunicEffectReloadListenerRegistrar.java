package net.revilodev.runic.runes;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.stat.RuneStatDefinitions;
import net.revilodev.runic.gear.CorruptionRules;

@EventBusSubscriber(modid = RunicMod.MOD_ID)
public final class RunicEffectReloadListenerRegistrar {
    private RunicEffectReloadListenerRegistrar() {
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent e) {
        e.addListener(new RunicEffectEnchantmentData());
        e.addListener(new RuneStatDefinitions());
        e.addListener(new CorruptionRules());
        e.addListener(new RunicTargetRules());
    }
}
