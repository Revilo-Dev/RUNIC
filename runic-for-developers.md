# Runic for developers

Runic stores upgrades on the gear `ItemStack`. Rune items are only one input
source; loot tables, other mods, commands, recipes, and custom screens can all
create or apply upgrades without creating a rune item.

## Public API

Use `RunicGear` for simple integrations:

```java
RunicGear.setBaseStats(stack,
        RuneStats.single(RuneStatType.ATTACK_DAMAGE, 3.0F));
RunicGear.addStats(stack, RuneStats.singleUnrolled(RuneStatType.POWER), random, false);
RunicGear.addInscription(stack, GearAttribute.REINFORCED, 1);
RunicGear.addMythic(stack, ResourceLocation.fromNamespaceAndPath("my_mod", "storm"));
RunicGear.addEffect(stack, enchantmentHolder, 2);
```

For custom UIs, loot generators, and automation use `RunicUpgradeService`.
It validates the registered upgrade type, item target, slot cost, capacity,
and effect-specific constraints on a copy before changing the live stack:

```java
RunicUpgrade upgrade = new RunicUpgrade(
        ResourceLocation.fromNamespaceAndPath("runic", "stat"),
        Optional.of(ResourceLocation.fromNamespaceAndPath("runic", "power")),
        0.0F, 1);

RunicUpgradePreview preview = RunicUpgradeService.preview(
        stack, upgrade, registries, random);
if (preview.allowed()) {
    RunicUpgradeService.apply(stack, upgrade, registries, random);
}
```

`RunicUpgradePreview` reports the reason for rejection, slot cost, remaining
slots, capacity used, capacity maximum, and a candidate result stack. Never
accept client-provided totals or rolls; call the service on the server.

## Upgrade types

`RunicUpgradeType` is registry-backed at `runic:runic_upgrade_type`. Built-in
types are `runic:stat`, `runic:effect`, `runic:attribute`, and `runic:mythic`.
Other mods can register a type with a slot cost, validator, and applier rather
than adding another enum constant. Applied requests are recorded in the
`runic:runic_upgrades` data component for audit and migration tooling.

## Stored data and derived values

Persistent runic values use registered NeoForge data components:

- `runic:rune_stats` and `runic:rune_stat_stacks`
- `runic:gear_attributes`
- `runic:runic_state` for corruption, synergies, relics, and mythic state
- `runic:mythic_rune_item`, base-item and durability baselines
- `runic:runic_upgrades` and the transient `runic:runic_preview`

Attribute modifiers and maximum durability are derived from stored stats by
`RuneAttributeApplier.rebuild`. Rebuilds clear the old derived values first,
then apply the same deterministic result, which avoids duplicate modifiers
when stacks move between item types or are synchronized in multiplayer.

Old `CUSTOM_DATA` branches are read once by `RunicDataMigration`, converted to
components, and removed while unrelated custom data is preserved. The
`runic:runic_data_version` component records the migration version.

Call `RunicUpgradeService.rebuildDerivedState(stack)` after an integration
changes stored runic components. `runic:runic_upgrades` stores applied upgrade
history and should not be mutated directly by integrations.

## Datapack definitions

All reload definitions are server-authoritative and malformed entries are
ignored with a warning rather than partially corrupting live item state.

### Stat definitions

Files under `data/<namespace>/runic_stats/` use the stat id as the filename:

```json
{
  "min": 4.0,
  "max": 8.0,
  "etching_min": 2.0,
  "etching_max": 5.0,
  "cap": 20.0,
  "percent_based": true,
  "roll_step": 1.0
}
```

Set `enabled` to `false` to remove a stat from rolls, loot, recipes, and JEI
without removing its stable enum id. It defaults to `true` when omitted.

### Rarity and weights

Files under `data/<namespace>/rarities/` can override entries and roll weights:

```json
{
  "default": "common",
  "entries": {
    "runic:stat/power": "rare",
    "my_mod:enchantment/void": "epic"
  },
  "weights": {
    "common": 20,
    "rare": 4,
    "epic": 1
  }
}
```

### Effects

`data/<namespace>/runic_effects/*.json` supports the existing allowlist fields
`effects`, `add`, and `remove`, plus codec-backed behavior:

```json
{
  "effects": ["minecraft:poison"],
  "chance_multiplier": 1.25,
  "duration_multiplier": 1.5,
  "amplifier_bonus": 1
}
```

### Slots and targeting

`data/<namespace>/rune_slots/*.json` supports the existing grouped format and
codec-backed rules:

```json
{
  "rules": [
    {"item": "minecraft:diamond_sword", "slots": 4},
    {"tag": "minecraft:pickaxes", "slots": 3},
    {"type": "bow", "slots": 2}
  ]
}
```

`data/<namespace>/runic_targets/*.json` can restrict a category by item or
tag. Once a category has rules, only matching included rules are accepted:

```json
{
  "category": "weapon",
  "tags": ["c:tools/weapon"],
  "include": true
}
```

### Corruption rules

`data/<namespace>/corruption_rules/*.json` overrides corruption chances and
attribute pools while retaining config values as fallbacks:

```json
{
  "negative_chance": {"tainted": 0.10, "corrupted": 0.25, "critical": 0.50},
  "positive_chance": {"corrupted": 0.05, "critical": 0.15},
  "negative_attributes": {
    "tainted": ["brittle", "instable"],
    "critical": ["brittle", "cursed"]
  },
  "positive_attributes": {
    "corrupted": ["reinforced"],
    "critical": ["reinforced", "ancient"]
  }
}
```

## Events and hooks

Other mods can subscribe on `NeoForge.EVENT_BUS` to:

- `RunicStatRollEvent` to modify or replace a rolled stat value
- `RunicUpgradeAttemptEvent` to cancel an upgrade before validation
- `RunicUpgradeRejectedEvent` to observe a rejection reason
- `RunicEffectCalculationEvent` to modify chance, duration, or amplifier
- `RunicTooltipEvent` to append or alter tooltip lines

These hooks are intentionally emitted around server-side calculations. Keep
client-only rendering in client event handlers and do not trust client values.

## Enchantment handling

Runic effect enchantments are validated through `RunicEffectEnchantments` and
`RuneItem.isEffectEnchantment`; direct gear enchantments and stored enchantment
components are handled separately from rune-item contents. Apply effects with
`RunicGear.addEffect` or the upgrade service so compatibility, level clamping,
slot synchronization, and capacity checks remain consistent.

## Tests and builds

Unit tests cover pure capacity, stacking, registry, and codec behavior.
`RunicGameTests` covers base loot stats, capacity rejection, and component copy
synchronization. Run them with:

```text
gradlew.bat test
gradlew.bat runGameTestServer
```

The repository now includes a Gradle 8.14.3 wrapper. This fixes the Gradle 9
failure involving `org.gradle.util.internal.GUtil.toCamelCase`; the old
NeoGradle plugin calls an API removed by Gradle 9. The current build remains on
NeoGradle for compatibility. Migrating to ModDevGradle should be a separate
release-sized change: update the plugin, run configuration DSL, mappings, and
dependency declarations together, then verify client, server, data generation,
and GameTest runs. `build/artisan-edit.cjs` is not part of that fix and should
not be used as a Gradle migration mechanism.

## Suggested next improvements

1. Replace enum-backed `RuneStatType` and `GearAttribute` with fully dynamic
   registry definitions after a compatibility period.
2. Add a transaction object to the upgrade service for multi-step upgrades,
   consuming inputs only after the final server-side commit.
3. Add explicit service policies for slot refunding, corruption changes, and
   rollback so every screen and recipe uses identical rules.
4. Add reload snapshots and diagnostics commands that list active definitions,
   rejection reasons, and rebuild timings for modpack authors.
5. Add network schema tests for old and new stacks, including two-player menu
   synchronization and reloads while menus are open.
