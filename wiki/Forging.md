# Forging

Forging is the process of changing gear in the Artisan's Workbench. Put the gear in the target slot and a rune, etching, inscription, mythic rune, or relic in the enhancement slot. The preview shows the exact resulting item before the operation is accepted.

Forging commits the server-generated preview, including random stat values, synergy results, and corruption consequences. Repeated container notifications do not reroll unchanged inputs. Purification's Cleanse button cycles through eligible negative attributes before forging.

## Artisan batch forging

The 280×166 workbench has eight enhancement inputs on the left, eight inscription inputs on the right, and a central gear input. Inputs are processed top-to-bottom in row order, enhancements first and inscriptions second. One item is consumed from each occupied input only when the complete batch is valid and forged. Extraction outputs are delivered only after committing the batch. An invalid operation blocks the entire batch without consuming inputs.

The right panel previews the resulting equipment, with scrollable base stats, stat enhancements, effect enhancements, synergies, mythics, artifact/relic, and attributes. Green text marks changed stat values and added enchantments. Yellow stars mark eligible, not-yet-unlocked synergy combinations; hover for the chance. Scores are comparative indicators: damage reaches 100 at 20 attack damage, speed at 4 attacks per second, and power at a combined 100% ranged/ability power. They are not damage-per-second estimates.

## Optional enhancement capacity

Stat enhancements may be repeated. Successive copies of the same stat contribute 100%, 50%, 33.3%, 25%, etc. of their rolled value. Each copy consumes a rune slot; normal stat caps and the optional capacity limit remain enforced. Stack counts persist on the item and are shown in detailed gear tooltips and the expanded workbench stat row. Extraction/removal of a stat removes that stat's combined value and stack count.

`forging.use_capacity_system` defaults to `false`. Enabling it adds a power budget alongside rune slots. The default item budget is `forging.capacity_percent = 100`. Customize individual item limits with `forging.item_capacity_overrides = ["minecraft:diamond_sword=120"]`.

Stat costs scale from 8 to 20 capacity at normal rune strength, up to 32 for overforged values. Effect enchantments cost 10 per level and mythics cost 25. Override costs with `forging.capacity_costs = ["runic:stat/attack_damage=20", "minecraft:mending=30"]`. Synergy bonuses and relic sockets do not consume this budget. The server validates the final batch and synchronizes the capacity display; existing gear is not stripped when enabling the option.

## Capacity

Normal runes and etchings consume one rune slot per stat or effect. Synergies do not consume slots. Mythic runes require an available slot. Relics use a separate relic socket. An item at zero capacity cannot accept normal enhancements.

Slot priority is: global rune-slot disable, item blacklist, config whitelist override, stored capacity, datapack item capacity, datapack tag capacity, then detected/default gear type. A blacklist always wins. A whitelist entry such as `minecraft:stick=2` gives that item exactly two slots and overrides any existing allocation.

## Applying Enhancements

- Stat runes roll from the rune range; stat etchings roll from the etching range.
- Effect runes apply level 2; effect etchings apply level 1; both clamp to the enchantment maximum.
- Existing incompatible effect enchantments can block an application.
- Rune applications can trigger a compatible synergy roll. Etchings cannot create synergies.
- Each rarity adds its configured corruption: Common 1, Uncommon 1, Rare 2, Epic 2, Legendary 3, Mythic 20, and an etching adds 1 by default.

## Synergy Rolls

The default synergy chance is 20%, plus 20 percentage points per Synergy Potential level, capped at 80%. Success adds 5 corruption. Failure adds 2; Fractured gear adds another 5. Resonance inscriptions raise Synergy Potential and immediately attempt available synergies.

## Limits

Exhausted gear cannot be forged. Dissonant gear cannot gain Synergy Potential or mythic runes. Stat caps are always enforced; Upgrade and Cursed inscriptions are the controlled ways to reach or exceed them.
