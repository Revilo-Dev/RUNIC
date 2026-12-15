package net.revilodev.runic.runes;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;
import net.revilodev.runic.RunicConfig;

import java.util.HashSet;
import java.util.Set;

public final class RunicEffectEnchantments {
    // built in effect whitelist
    private static final Set<Identifier> BUILTIN_EFFECTS = Set.of(
            Identifier.fromNamespaceAndPath("aether", "renewal"),

            Identifier.fromNamespaceAndPath("combat_roll", "acrobat"),
            Identifier.fromNamespaceAndPath("combat_roll", "longfooted"),
            Identifier.fromNamespaceAndPath("combat_roll", "multi_roll"),

            Identifier.fromNamespaceAndPath("create", "capacity"),
            Identifier.fromNamespaceAndPath("create", "potato_recovery"),

            Identifier.fromNamespaceAndPath("deeperdarker", "catalysis"),
            Identifier.fromNamespaceAndPath("deeperdarker", "discharge"),
            Identifier.fromNamespaceAndPath("deeperdarker", "sculk_smite"),

            Identifier.fromNamespaceAndPath("dungeons_arise", "discharge"),
            Identifier.fromNamespaceAndPath("dungeons_arise", "ensnaring"),
            Identifier.fromNamespaceAndPath("dungeons_arise", "lolths_curse"),
            Identifier.fromNamespaceAndPath("dungeons_arise", "purification"),
            Identifier.fromNamespaceAndPath("dungeons_arise", "voltaic_shot"),

            Identifier.fromNamespaceAndPath("expanded_combat", "blocking"),
            Identifier.fromNamespaceAndPath("expanded_combat", "ground_slam"),

            Identifier.fromNamespaceAndPath("farmersdelight", "backstabbing"),

            Identifier.fromNamespaceAndPath("mysticalagriculture", "mystical_enlightenment"),
            Identifier.fromNamespaceAndPath("mysticalagriculture", "soul_siphoner"),

            Identifier.fromNamespaceAndPath("simplyswords", "catalysis"),
            Identifier.fromNamespaceAndPath("simplyswords", "fire_react"),
            Identifier.fromNamespaceAndPath("simplyswords", "soul_siphoner"),

            Identifier.fromNamespaceAndPath("supplementaries", "stasis"),

            Identifier.fromNamespaceAndPath("twilightforest", "chill_aura"),
            Identifier.fromNamespaceAndPath("twilightforest", "destruction"),
            Identifier.fromNamespaceAndPath("twilightforest", "fire_react"),

            Identifier.withDefaultNamespace("aqua_affinity"),
            Identifier.withDefaultNamespace("depth_strider"),
            Identifier.withDefaultNamespace("feather_falling"),

            Identifier.withDefaultNamespace("binding_curse"),
            Identifier.withDefaultNamespace("breach"),
            Identifier.withDefaultNamespace("channeling"),
            Identifier.withDefaultNamespace("density"),
            Identifier.withDefaultNamespace("flame"),
            Identifier.withDefaultNamespace("impaling"),
            Identifier.withDefaultNamespace("infinity"),
            Identifier.withDefaultNamespace("looting"),
            Identifier.withDefaultNamespace("luck_of_the_sea"),
            Identifier.withDefaultNamespace("multishot"),
            Identifier.withDefaultNamespace("respiration"),
            Identifier.withDefaultNamespace("riptide"),
            Identifier.withDefaultNamespace("fortune"),
            Identifier.withDefaultNamespace("frost_walker"),
            Identifier.withDefaultNamespace("loyalty"),
            Identifier.withDefaultNamespace("lure"),
            Identifier.withDefaultNamespace("mending"),
            Identifier.withDefaultNamespace("piercing"),
            Identifier.withDefaultNamespace("punch"),
            Identifier.withDefaultNamespace("silk_touch"),
            Identifier.withDefaultNamespace("soul_speed"),
            Identifier.withDefaultNamespace("swift_sneak"),
            Identifier.withDefaultNamespace("thorns"),
            Identifier.withDefaultNamespace("vanishing_curse"),
            Identifier.withDefaultNamespace("wind_burst")
    );

    private static Set<Identifier> loadedEffects = new HashSet<>(BUILTIN_EFFECTS);

    private RunicEffectEnchantments() {
    }

    public static Set<Identifier> allowedEffectIds() {
        Set<Identifier> allowed = new HashSet<>(loadedEffects);
        allowed.addAll(RunicConfig.enchantmentWhitelist());
        return Set.copyOf(allowed);
    }

    public static boolean isEffectEnchantment(Holder<Enchantment> holder) {
        return holder.unwrapKey()
                .map(ResourceKey::identifier)
                .map(id -> loadedEffects.contains(id) || RunicConfig.isEnchantmentWhitelisted(id))
                .orElse(false);
    }

    public static void replaceDatapackEffects(Set<Identifier> additions, Set<Identifier> removals) {
        // datapacks extend then prune the builtin list
        Set<Identifier> next = new HashSet<>(BUILTIN_EFFECTS);
        next.addAll(additions);
        next.removeAll(removals);
        loadedEffects = next;
    }

    public static void importFromNetwork(Set<Identifier> ids) {
        // client copy from server sync
        loadedEffects = new HashSet<>(ids);
    }

    public static void register(Identifier id) {
        if (id == null) return;
        Set<Identifier> next = new HashSet<>(loadedEffects);
        next.add(id);
        loadedEffects = next;
    }

    public static void unregister(Identifier id) {
        if (id == null) return;
        Set<Identifier> next = new HashSet<>(loadedEffects);
        next.remove(id);
        loadedEffects = next;
    }
}
