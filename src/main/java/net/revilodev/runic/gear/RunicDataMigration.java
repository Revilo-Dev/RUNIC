package net.revilodev.runic.gear;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.revilodev.runic.registry.ModDataComponents;
import net.revilodev.runic.stat.RuneStatType;
import net.revilodev.runic.stat.RuneStats;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class RunicDataMigration {
    private static final String ROOT = "runic";
    private static final String STATS = "runic_stats";
    private static final String BASE_ITEM = "runic_base_item";
    private static final String STACKS = "runic_stat_stacks";
    private static final String CORRUPTION = "corruption";
    private static final String SYNERGY_POTENTIAL = "synergy_potential";
    private static final String SYNERGIES = "synergies";
    private static final String RELIC_SOCKET = "relic_socket";
    private static final String RELIC = "relic";
    private static final String MYTHIC_RUNES = "mythic_runes";
    private static final String MYTHIC_RUNE_ITEM = "mythic_rune_item";
    private static final String CURSED_APPLIED = "cursed_applied";
    private static final String BASE_DAMAGE = "runic_base_max_damage";
    private static final String LEECHING_FROM_ETCHING = "leeching_from_etching";
    private static final String GEAR_ATTRIBUTES = "gear_attributes";

    private RunicDataMigration() {}

    public static void migrate(ItemStack stack) {
        if (stack.isEmpty() || stack.has(ModDataComponents.RUNIC_DATA_VERSION.get())) return;
        CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
        if (custom == null) return;
        CompoundTag root = custom.copyTag();
        boolean changed = false;

        if (root.contains(STATS, Tag.TAG_COMPOUND)) {
            RuneStats stats = RuneStats.load(root.getCompound(STATS));
            if (!stats.isEmpty()) stack.set(ModDataComponents.RUNE_STATS.get(), stats);
            root.remove(STATS);
            changed = true;
        }
        if (root.contains(STACKS, Tag.TAG_COMPOUND)) {
            Map<RuneStatType, Integer> stacks = new EnumMap<>(RuneStatType.class);
            CompoundTag values = root.getCompound(STACKS);
            for (String key : values.getAllKeys()) {
                RuneStatType type = RuneStatType.byId(key);
                if (type != null) stacks.put(type, Math.max(1, values.getInt(key)));
            }
            if (!stacks.isEmpty()) stack.set(ModDataComponents.RUNE_STAT_STACKS.get(), Map.copyOf(stacks));
            root.remove(STACKS);
            changed = true;
        }
        if (root.contains(BASE_ITEM, Tag.TAG_STRING)) {
            ResourceLocation id = ResourceLocation.tryParse(root.getString(BASE_ITEM));
            if (id != null) stack.set(ModDataComponents.RUNE_BASE_ITEM.get(), id);
            root.remove(BASE_ITEM);
            changed = true;
        }
        if (root.contains(BASE_DAMAGE, Tag.TAG_INT)) {
            stack.set(ModDataComponents.RUNE_BASE_MAX_DAMAGE.get(), Math.max(1, root.getInt(BASE_DAMAGE)));
            root.remove(BASE_DAMAGE);
            changed = true;
        }
        CompoundTag runic = root.contains(ROOT, Tag.TAG_COMPOUND) ? root.getCompound(ROOT) : null;
        if (runic != null) {
            RunicState state = new RunicState(
                    RunicState.CURRENT_VERSION,
                    runic.getInt(CORRUPTION),
                    runic.getInt(SYNERGY_POTENTIAL),
                    readIds(runic, SYNERGIES),
                    runic.getBoolean(RELIC_SOCKET),
                    readId(runic, RELIC),
                    readIds(runic, MYTHIC_RUNES));
            if (!state.equals(RunicState.EMPTY)) stack.set(ModDataComponents.RUNIC_STATE.get(), state);
            if (runic.contains(GEAR_ATTRIBUTES, Tag.TAG_COMPOUND)) {
                Map<GearAttribute, Integer> attributes = new EnumMap<>(GearAttribute.class);
                CompoundTag values = runic.getCompound(GEAR_ATTRIBUTES);
                for (String key : values.getAllKeys()) {
                    GearAttribute attribute = GearAttribute.fromIdOptional(key).orElse(null);
                    if (attribute != null) {
                        int level = Math.min(GearAttributes.MAX_LEVEL, Math.max(0, values.getInt(key)));
                        if (level > 0) attributes.put(attribute, level);
                    }
                }
                if (!attributes.isEmpty()) stack.set(ModDataComponents.GEAR_ATTRIBUTES.get(), Map.copyOf(attributes));
            }
            if (runic.contains(MYTHIC_RUNE_ITEM, Tag.TAG_STRING)) {
                ResourceLocation id = ResourceLocation.tryParse(runic.getString(MYTHIC_RUNE_ITEM));
                if (id != null) stack.set(ModDataComponents.MYTHIC_RUNE_ITEM.get(), id);
            }
            if (runic.contains(CURSED_APPLIED, Tag.TAG_INT)) {
                stack.set(ModDataComponents.CURSED_APPLIED_LEVEL.get(), Math.max(0, runic.getInt(CURSED_APPLIED)));
            }
            if (runic.contains(LEECHING_FROM_ETCHING, Tag.TAG_BYTE)) {
                stack.set(ModDataComponents.LEECHING_FROM_ETCHING.get(), runic.getBoolean(LEECHING_FROM_ETCHING));
            }
            root.remove(ROOT);
            changed = true;
        }
        if (changed) {
            if (root.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
            else stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
            stack.set(ModDataComponents.RUNIC_DATA_VERSION.get(), RunicState.CURRENT_VERSION);
        }
    }

    private static Optional<ResourceLocation> readId(CompoundTag tag, String key) {
        if (!tag.contains(key, Tag.TAG_STRING)) return Optional.empty();
        return Optional.ofNullable(ResourceLocation.tryParse(tag.getString(key)));
    }

    private static List<ResourceLocation> readIds(CompoundTag tag, String key) {
        if (!tag.contains(key, Tag.TAG_LIST)) return List.of();
        List<ResourceLocation> ids = new ArrayList<>();
        ListTag list = tag.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(list.getString(i));
            if (id != null) ids.add(id);
        }
        return List.copyOf(ids);
    }
}
