package net.revilodev.runic.runes;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.stat.RuneStatDefinitions;
import net.revilodev.runic.gear.CorruptionRules;

@EventBusSubscriber(modid = RunicMod.MOD_ID)
public final class RunicEffectReloadListenerRegistrar {
    private RunicEffectReloadListenerRegistrar() {
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddServerReloadListenersEvent e) {
        e.addListener(Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "runic_effects"), new RunicEffectEnchantmentData());
        e.addListener(Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "rune_stats"), new RuneStatDefinitions());
        e.addListener(Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "corruption_rules"), new CorruptionRules());
        e.addListener(Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "runic_targets"), new RunicTargetRules());
    }
}
