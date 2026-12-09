package net.revilodev.runic.registry;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.api.RunicUpgradeType;

public final class ModRunicUpgradeTypes {
    public static final ResourceKey<Registry<RunicUpgradeType>> KEY =
            ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath(RunicMod.MOD_ID, "runic_upgrade_type"));
    public static final DeferredRegister<RunicUpgradeType> TYPES = DeferredRegister.create(KEY, RunicMod.MOD_ID);
    public static final Registry<RunicUpgradeType> REGISTRY = TYPES.makeRegistry(builder -> builder.sync(true));

    public static final DeferredHolder<RunicUpgradeType, RunicUpgradeType> STAT = TYPES.register("stat",
            () -> new RunicUpgradeType(1, true, (stack, upgrade) -> upgrade.key().isPresent()));
    public static final DeferredHolder<RunicUpgradeType, RunicUpgradeType> EFFECT = TYPES.register("effect",
            () -> new RunicUpgradeType(1, true, (stack, upgrade) -> upgrade.key().isPresent()));
    public static final DeferredHolder<RunicUpgradeType, RunicUpgradeType> MYTHIC = TYPES.register("mythic",
            () -> new RunicUpgradeType(1, true, (stack, upgrade) -> upgrade.key().isPresent()));
    public static final DeferredHolder<RunicUpgradeType, RunicUpgradeType> ATTRIBUTE = TYPES.register("attribute",
            () -> new RunicUpgradeType(0, false, (stack, upgrade) -> upgrade.key().isPresent()));

    private ModRunicUpgradeTypes() {}
}
