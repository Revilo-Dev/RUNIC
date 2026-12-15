package net.revilodev.runic.datagen;

import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import java.util.List;
import java.util.Set;

public final class ModDatapackEntries {

    public static final RegistrySetBuilder BUILDER = new RegistrySetBuilder();

    static {
        BUILDER.add(ModRecipeProvider.create());
        BUILDER.add(
                Registries.LOOT_TABLE,
                new LootTableProvider(
                        Set.of(),
                        List.of(new LootTableProvider.SubProviderEntry(
                                ModBlockLootTableProvider::new,
                                LootContextParamSets.BLOCK
                        ))
                )
        );
    }
}
