package net.revilodev.runic.stat;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.revilodev.runic.RunicConfig;
import net.revilodev.runic.runes.RuneAttributeApplier;
import net.revilodev.runic.registry.ModDataComponents;
import net.neoforged.neoforge.common.NeoForge;
import net.revilodev.runic.event.RunicStatRollEvent;

import java.util.EnumMap;
import java.util.Map;



public final class RuneStats {

    // custom data keys
    public static final String NBT_KEY = "runic_stats";
    private static final String BASE_ITEM_KEY = "runic_base_item";
    private static final RuneStats EMPTY = new RuneStats(new EnumMap<>(RuneStatType.class));
    public static final Codec<RuneStats> CODEC = Codec.unboundedMap(RuneStatType.CODEC, Codec.FLOAT)
            .xmap(values -> {
                EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
                map.putAll(values);
                return map.isEmpty() ? EMPTY : new RuneStats(map);
            }, RuneStats::view);

    // active stat values by type
    final EnumMap<RuneStatType, Float> values;

    public RuneStats(EnumMap<RuneStatType, Float> values) {
        this.values = new EnumMap<>(values);
    }

    public float get(RuneStatType type) {
        return values.getOrDefault(type, 0.0F);
    }

    // exact key presence
    public boolean has(RuneStatType type) {
        return values.containsKey(type);
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }

    public Map<RuneStatType, Float> view() {
        return Map.copyOf(values);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RuneStats stats && values.equals(stats.values);
    }

    @Override
    public int hashCode() {
        return values.hashCode();
    }

    // preview rolls without storing them
    public RuneStats rolledForTooltip() {
        return rollForApplication(this, RandomSource.create());
    }

    // save only live stat values
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        for (Map.Entry<RuneStatType, Float> e : values.entrySet()) {
            float v = e.getValue();
            if (v != 0.0F) {
                tag.putFloat(e.getKey().id(), v);
            }
        }
        return tag;
    }

    // rebuild enum keyed stats from saved ids
    public static RuneStats load(CompoundTag tag) {
        EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
        for (String key : tag.keySet()) {
            RuneStatType type = RuneStatType.byId(key);
            if (type != null) {
                map.put(type, tag.getFloatOr(key, 0.0F));
            }
        }
        return map.isEmpty() ? EMPTY : new RuneStats(map);
    }

    public static RuneStats empty() {
        return EMPTY;
    }

    public static RuneStats single(RuneStatType type, float value) {
        EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
        map.put(type, value);
        return new RuneStats(map);
    }

    // negative value marks a pending roll
    public static RuneStats singleUnrolled(RuneStatType type) {
        return single(type, -1.0F);
    }

    // normal rune application path
    public static RuneStats rollForApplication(RuneStats template, RandomSource random) {
        return rollForApplication(template, random, false);
    }

    // rolls for application
    public static RuneStats rollForApplication(RuneStats template, RandomSource random, boolean etching) {
        if (template == null || template.isEmpty()) {
            return EMPTY;
        }

        // roll unresolved values when the rune is applied
        EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
        for (Map.Entry<RuneStatType, Float> e : template.values.entrySet()) {
            RuneStatType type = e.getKey();
            float v = e.getValue();

            // unresolved entries roll here
            if (v < 0.0F) {
                v = etching ? type.rollEtching(random) : type.roll(random);
                RunicStatRollEvent event = new RunicStatRollEvent(type, v, etching, random);
                NeoForge.EVENT_BUS.post(event);
                v = event.value();
            }
            if (v != 0.0F) {
                map.put(type, v);
            }
        }
        return map.isEmpty() ? EMPTY : new RuneStats(map);
    }

    public static RuneStats combine(RuneStats base, RuneStats add) {
        return combine(base, add, true);
    }

    // optional cap aware merge
    public static RuneStats combine(RuneStats base, RuneStats add, boolean respectCaps) {
        if ((base == null || base.isEmpty()) && (add == null || add.isEmpty())) {
            return EMPTY;
        }

        // start from existing stats then merge new ones
        EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);

        if (base != null && !base.isEmpty()) {
            map.putAll(base.values);
        }

        // add onto existing values one type at a time
        if (add != null && !add.isEmpty()) {
            for (Map.Entry<RuneStatType, Float> e : add.values.entrySet()) {
                RuneStatType type = e.getKey();
                float existing = map.getOrDefault(type, 0.0F);
                float added = e.getValue();
                float sum = existing + added;

                // optional per stat cap
                float cap = type.cap();
                if (respectCaps && cap > 0.0F && sum > cap) {
                    sum = cap;
                }

                map.put(type, sum);
            }
        }

        return map.isEmpty() ? EMPTY : new RuneStats(map);
    }

    public static RuneStats get(ItemStack stack) {
        net.revilodev.runic.gear.RunicDataMigration.migrate(stack);
        RuneStats component = stack.get(ModDataComponents.RUNE_STATS.get());
        if (component != null) return component;
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag root = data.copyTag();
        if (root == null || !root.contains(NBT_KEY)) {
            return EMPTY;
        }
        // stats live under one custom data key
        return load(root.getCompoundOrEmpty(NBT_KEY));
    }

    public static void set(ItemStack stack, RuneStats stats) {
        RuneStats value = stats == null ? EMPTY : stats;
        net.revilodev.runic.gear.RunicDataMigration.migrate(stack);
        if (!value.isEmpty()) stack.set(ModDataComponents.RUNE_STATS.get(), value);
        else stack.remove(ModDataComponents.RUNE_STATS.get());
        Map<RuneStatType, Integer> existing = stack.get(ModDataComponents.RUNE_STAT_STACKS.get());
        if (existing != null && !existing.isEmpty()) {
            EnumMap<RuneStatType, Integer> counts = new EnumMap<>(RuneStatType.class);
            existing.forEach((type, count) -> { if (value.has(type)) counts.put(type, count); });
            if (counts.isEmpty()) stack.remove(ModDataComponents.RUNE_STAT_STACKS.get());
            else stack.set(ModDataComponents.RUNE_STAT_STACKS.get(), Map.copyOf(counts));
        }
        if (!value.isEmpty()) {
            Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (itemId != null) stack.set(ModDataComponents.RUNE_BASE_ITEM.get(), itemId);
        } else stack.remove(ModDataComponents.RUNE_BASE_ITEM.get());
        RuneAttributeApplier.rebuild(stack, value);
    }

    public static boolean needsRebuildForCurrentItem(ItemStack stack) {
        RuneStats stats = get(stack);
        if (stats == null || stats.isEmpty()) return false;
        Identifier storedId = stack.get(ModDataComponents.RUNE_BASE_ITEM.get());
        Identifier currentId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return storedId == null || currentId == null || !currentId.equals(storedId);
    }

    public static float getTotalFromEquipment(LivingEntity entity, RuneStatType type) {
        if (entity == null || type == null) return 0.0F;
        float total = 0.0F;
        // sum every equipped item with runic stats
        for (net.minecraft.world.entity.EquipmentSlot slot : net.minecraft.world.entity.EquipmentSlot.VALUES) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                total += get(stack).get(type);
            }
        }
        return total;
    }
}
