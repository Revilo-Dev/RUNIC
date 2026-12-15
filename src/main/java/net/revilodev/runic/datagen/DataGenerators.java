package net.revilodev.runic.datagen;

import net.neoforged.neoforge.data.event.GatherDataEvent;

public final class DataGenerators {
    private DataGenerators() {}

    public static void gatherServerData(GatherDataEvent.Server event) {
        event.getDefaultPackGenerator().createReloadableRegistryObjects(ModDatapackEntries.BUILDER);
        event.createProvider(packOutput -> new ModGLMProvider(packOutput, event.getReloadableLookupProvider()));
        event.createProvider(ModLootModifierIndexProvider::new);
        event.createProvider(ModBlockTagProvider::new);
        event.createProvider(ModEnchantmentProvider::new);
        addLanguageProviders(event);
    }

    public static void gatherClientData(GatherDataEvent.Client event) {
        addLanguageProviders(event);
    }

    private static void addLanguageProviders(GatherDataEvent event) {
        event.createProvider(ModItemModelProvider::new);
        event.createProvider(RunicLangProviders.EN_US::new);
        event.createProvider(RunicLangProviders.EN_GB::new);
        event.createProvider(RunicLangProviders.EN_AU::new);
        event.createProvider(RunicLangProviders.EN_CA::new);
        event.createProvider(RunicLangProviders.EN_NZ::new);
    }
}
