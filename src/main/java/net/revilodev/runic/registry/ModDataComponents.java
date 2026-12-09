package net.revilodev.runic.registry;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.api.RunicUpgrade;
import net.revilodev.runic.gear.RunicState;
import net.revilodev.runic.gear.GearAttribute;
import net.revilodev.runic.stat.RuneStats;
import net.revilodev.runic.stat.RuneStatType;

import java.util.List;
import java.util.Map;

public final class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, RunicMod.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RUNE_SLOTS_USED =
            DATA_COMPONENT_TYPES.register("rune_slots_used", () ->
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RUNE_EXPANSIONS_USED =
            DATA_COMPONENT_TYPES.register("rune_expansions_used", () ->
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RUNE_SLOTS_CAPACITY =
            DATA_COMPONENT_TYPES.register("rune_slots_capacity", () ->
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RuneStatType>> RUNE_STAT_TYPE =
            DATA_COMPONENT_TYPES.register("rune_stat_type", () ->
                    DataComponentType.<RuneStatType>builder()
                            .persistent(RuneStatType.CODEC)
                            .networkSynchronized(RuneStatType.STREAM_CODEC)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RuneStats>> RUNE_STATS =
            DATA_COMPONENT_TYPES.register("rune_stats", () ->
                    DataComponentType.<RuneStats>builder()
                            .persistent(RuneStats.CODEC)
                            .networkSynchronized(ByteBufCodecs.fromCodec(RuneStats.CODEC))
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Map<RuneStatType, Integer>>> RUNE_STAT_STACKS =
            DATA_COMPONENT_TYPES.register("rune_stat_stacks", () ->
                    DataComponentType.<Map<RuneStatType, Integer>>builder()
                            .persistent(Codec.unboundedMap(RuneStatType.CODEC, Codec.INT))
                            .networkSynchronized(ByteBufCodecs.fromCodec(Codec.unboundedMap(RuneStatType.CODEC, Codec.INT)))
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Map<GearAttribute, Integer>>> GEAR_ATTRIBUTES =
            DATA_COMPONENT_TYPES.register("gear_attributes", () ->
                    DataComponentType.<Map<GearAttribute, Integer>>builder()
                            .persistent(Codec.unboundedMap(GearAttribute.CODEC, Codec.INT))
                            .networkSynchronized(ByteBufCodecs.fromCodec(Codec.unboundedMap(GearAttribute.CODEC, Codec.INT)))
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<RunicState>> RUNIC_STATE =
            DATA_COMPONENT_TYPES.register("runic_state", () ->
                    DataComponentType.<RunicState>builder()
                            .persistent(RunicState.CODEC)
                            .networkSynchronized(ByteBufCodecs.fromCodec(RunicState.CODEC))
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RUNE_BASE_MAX_DAMAGE =
            DATA_COMPONENT_TYPES.register("rune_base_max_damage", () ->
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> MYTHIC_RUNE_ITEM =
            DATA_COMPONENT_TYPES.register("mythic_rune_item", () ->
                    DataComponentType.<ResourceLocation>builder()
                            .persistent(ResourceLocation.CODEC)
                            .networkSynchronized(ByteBufCodecs.fromCodec(ResourceLocation.CODEC))
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResourceLocation>> RUNE_BASE_ITEM =
            DATA_COMPONENT_TYPES.register("rune_base_item", () ->
                    DataComponentType.<ResourceLocation>builder()
                            .persistent(ResourceLocation.CODEC)
                            .networkSynchronized(ByteBufCodecs.fromCodec(ResourceLocation.CODEC))
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RUNIC_DATA_VERSION =
            DATA_COMPONENT_TYPES.register("runic_data_version", () ->
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CURSED_APPLIED_LEVEL =
            DATA_COMPONENT_TYPES.register("cursed_applied_level", () ->
                    DataComponentType.<Integer>builder()
                            .persistent(Codec.INT)
                            .networkSynchronized(ByteBufCodecs.VAR_INT)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> LEECHING_FROM_ETCHING =
            DATA_COMPONENT_TYPES.register("leeching_from_etching", () ->
                    DataComponentType.<Boolean>builder()
                            .persistent(Codec.BOOL)
                            .networkSynchronized(ByteBufCodecs.BOOL)
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<RunicUpgrade>>> RUNIC_UPGRADES =
            DATA_COMPONENT_TYPES.register("runic_upgrades", () ->
                    DataComponentType.<List<RunicUpgrade>>builder()
                            .persistent(RunicUpgrade.CODEC.listOf())
                            .networkSynchronized(ByteBufCodecs.fromCodec(RunicUpgrade.CODEC.listOf()))
                            .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompoundTag>> RUNIC_PREVIEW =
            DATA_COMPONENT_TYPES.register("runic_preview", () ->
                    DataComponentType.<CompoundTag>builder()
                            .networkSynchronized(ByteBufCodecs.fromCodec(CompoundTag.CODEC))
                            .build());

    private ModDataComponents() {}
}
