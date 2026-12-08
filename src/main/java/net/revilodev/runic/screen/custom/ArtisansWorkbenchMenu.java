package net.revilodev.runic.screen.custom;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.revilodev.runic.RunicConfig;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.block.ModBlocks;
import net.revilodev.runic.event.EnchantBlacklist;
import net.revilodev.runic.gear.CorruptionBand;
import net.revilodev.runic.gear.GearAttribute;
import net.revilodev.runic.gear.GearAttributes;
import net.revilodev.runic.gear.RunicItemData;
import net.revilodev.runic.item.ModItems;
import net.revilodev.runic.item.EnhancementCategory;
import net.revilodev.runic.item.custom.EtchingItem;
import net.revilodev.runic.item.custom.RelicItem;
import net.revilodev.runic.item.custom.RuneItem;
import net.revilodev.runic.loot.rarity.EnhancementRarity;
import net.revilodev.runic.loot.rarity.EnhancementRarities;
import net.revilodev.runic.relic.RelicDefinition;
import net.revilodev.runic.relic.RelicRegistry;
import net.revilodev.runic.registry.ModDataComponents;
import net.revilodev.runic.mythic.MythicRuneRegistry;
import net.revilodev.runic.runes.RunicItemTargets;
import net.revilodev.runic.runes.RuneSlots;
import net.revilodev.runic.stat.RuneStatType;
import net.revilodev.runic.stat.RuneStats;
import net.revilodev.runic.synergy.SynergyRegistry;

import java.util.*;

public final class ArtisansWorkbenchMenu extends AbstractContainerMenu {
    public static final int BUTTON_FORGE = 0;
    public static final int BUTTON_PURIFICATION_BASE = 1;
    private static final List<GearAttribute> PURIFIABLE_ATTRIBUTES = List.of(
            GearAttribute.BRITTLE, GearAttribute.FRACTURED, GearAttribute.INSTABLE,
            GearAttribute.CHAOTIC, GearAttribute.CURSED, GearAttribute.OVERFORGED);

    // preview flags live on the output stack
    private static final String ROOT = "runic";
    private static final String PREVIEW_DELTA = "preview_delta";
    private static final String PREVIEW_INVALID = "preview_invalid";
    private static final String LEECHING_FROM_ETCHING = "leeching_from_etching";
    private static final int MAX_ATTR_LEVEL = 10;

    private final ContainerLevelAccess access;
    private final Level level;

    // slot 0 enhancement slot 1 target gear
    private final SimpleContainer input = new SimpleContainer(17) {
        @Override
        public void setChanged() {
            super.setChanged();
            ArtisansWorkbenchMenu.this.slotsChanged(this);
        }
    };

    private final ResultContainer preview = new ResultContainer();
    private final net.minecraft.world.inventory.SimpleContainerData capacityData = new net.minecraft.world.inventory.SimpleContainerData(5);
    private ItemStack previewGear = ItemStack.EMPTY;
    private final List<ItemStack> previewInputs = new ArrayList<>();
    private final List<ItemStack> extractionOutputs = new ArrayList<>();
    private int activeInputSlot;
    private GearAttribute purificationTarget;
    private GearAttribute previewPurificationTarget;
    private boolean forging;
    private static final Random RNG = new Random();

    private ArtisansWorkbenchMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(net.revilodev.runic.screen.ModMenuTypes.ARTISANS_WORKBENCH.get(), id);
        this.access = access;
        this.level = inv.player.level();
        addDataSlots(capacityData);

        for (int i = 0; i < 16; i++) {
            final boolean inscription = i >= 8;
            int n = i % 8;
            this.addSlot(new Slot(input, i, (inscription ? 117 : 27) + n % 2 * 18, 10 + n / 2 * 18) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return inscription ? isInscription(stack) : isEnhancementItem(stack);
                }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        this.addSlot(new Slot(input, 16, 79, 27) {
            @Override public boolean mayPlace(ItemStack stack) {
                return !isEnhancementItem(stack) && !isInscription(stack);
            }
            @Override public int getMaxStackSize() { return 1; }
        });

        this.addSlot(new Slot(preview, 0, 2000, 2000) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return false;
            }
        });

        int x = 8;
        int y = 84;

        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                this.addSlot(new Slot(inv, c + r * 9 + 9, x + c * 18, y + r * 18));

        for (int c = 0; c < 9; c++)
            this.addSlot(new Slot(inv, c, x + c * 18, y + 58));

        updatePreview();
    }

    public static ArtisansWorkbenchMenu server(int id, Inventory inv, Level level, BlockPos pos) {
        return new ArtisansWorkbenchMenu(id, inv, ContainerLevelAccess.create(level, pos));
    }

    public static ArtisansWorkbenchMenu client(int id, Inventory inv, BlockPos pos) {
        return new ArtisansWorkbenchMenu(id, inv, ContainerLevelAccess.create(inv.player.level(), pos));
    }

    public ItemStack getPreviewStack() {
        return this.preview.getItem(0);
    }

    public ItemStack getEnhancementStack() {
        return this.input.getItem(activeInputSlot);
    }

    public ItemStack getGearStack() {
        return this.input.getItem(16);
    }
    public boolean slotsOverflow() { return capacityData.get(4) != 0; }
    public boolean usesCapacity() { return capacityData.get(0) != 0; }
    public int capacityUsed() { return capacityData.get(1); }
    public int forgeRevision() { return capacityData.get(3); }
    public int capacityMaximum() { return capacityData.get(2); }

    @Override
    public void slotsChanged(Container container) {
        updatePreview();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= BUTTON_PURIFICATION_BASE && id < BUTTON_PURIFICATION_BASE + GearAttribute.values().length) {
            if (this.level.isClientSide) return true;
            GearAttribute selected = GearAttribute.values()[id - BUTTON_PURIFICATION_BASE];
            if (java.util.stream.IntStream.range(8, 16).noneMatch(i -> input.getItem(i).is(ModItems.PURIFICATION_INSCRIPTION.get()))
                    || !purificationTargets(getGearStack()).contains(selected)) return false;
            purificationTarget = selected;
            updatePreview();
            return true;
        }
        if (id != BUTTON_FORGE) return super.clickMenuButton(player, id);
        if (this.level.isClientSide) return true;
        // Reject stale requests rather than forging an outcome the player has not seen.
        if (!ItemStack.matches(previewGear, getGearStack())
                || !inputsMatchPreview()) {
            updatePreview();
            return false;
        }

        ItemStack outView = this.preview.getItem(0);
        if (outView.isEmpty()) return false;
        if (isPreviewInvalid(outView)) {
            String failureKey = getPreviewFailureKey(outView);
            if (failureKey != null && !failureKey.isBlank()) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(failureKey), true);
            }
            return false;
        }

        ItemStack enh = getEnhancementStack();
        ItemStack gear = this.input.getItem(16);
        if (previewInputs.stream().allMatch(ItemStack::isEmpty) || gear.isEmpty()) return false;

        if (RunicItemData.isExhausted(gear)) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.runic.exhausted"), true);
            return false;
        }

        ItemStack applied = outView.copy();
        applied.setCount(1);
        stripPreviewDelta(applied);
        if (ItemStack.isSameItemSameComponents(gear, applied) && gear.getDamageValue() == applied.getDamageValue()) {
            return false;
        }

        List<ItemStack> extracted = extractionOutputs.stream().map(ItemStack::copy).toList();
        forging = true;
        try {
            this.input.setItem(16, applied);
            consumeEnhancement();
        } finally {
            forging = false;
        }
        for (ItemStack drop : extracted) if (!player.getInventory().add(drop)) player.drop(drop, false);
        capacityData.set(3, (capacityData.get(3) + 1) % 30000);
        playUseSound();

        updatePreview();
        return true;
    }

    private boolean inputsMatchPreview() {
        if (previewInputs.size() != 16) return false;
        for (int i = 0; i < 16; i++) if (!ItemStack.matches(previewInputs.get(i), input.getItem(i))) return false;
        return true;
    }

    private void updatePreview() {
        if (this.level.isClientSide || forging) return;
        ItemStack gear = getGearStack();
        if (!purificationTargets(gear).contains(purificationTarget))
            purificationTarget = purificationTargets(gear).stream().findFirst().orElse(null);
        if (ItemStack.matches(previewGear, gear) && inputsMatchPreview()
                && previewPurificationTarget == purificationTarget) return;
        ItemStack out = gear.copy();
        extractionOutputs.clear();
        capacityData.set(4, 0);
        boolean any = false;
        for (int i = 0; i < 16; i++) {
            if (gear.isEmpty()) break;
            ItemStack enhancement = input.getItem(i);
            if (enhancement.isEmpty()) continue;
            any = true;
            activeInputSlot = i;
            ItemStack extracted = enhancement.is(ModItems.EXTRACTION_INSCRIPTION.get())
                    ? createExtractionEtching(out) : ItemStack.EMPTY;
            ItemStack next = computePreview(out, enhancement);
            if (next.isEmpty() || isPreviewInvalid(next)) {
                if (isEnhancementItem(enhancement) && effectiveRemaining(out) <= 0) capacityData.set(4, 1);
                out = createInvalidPreview(gear, "message.runic.batch_invalid");
                break;
            }
            stripPreviewDelta(next);
            out = next;
            if (!extracted.isEmpty()) extractionOutputs.add(extracted);
        }
        activeInputSlot = 0;
        if (!any || gear.isEmpty()) out = ItemStack.EMPTY;
        if (!out.isEmpty() && !isPreviewInvalid(out)) {
            if (net.revilodev.runic.runes.EnhancementCapacity.exceeds(out))
                out = createInvalidPreview(gear, "message.runic.capacity_exceeded");
            else {
                writePreviewDelta(gear, out);
                if (!RunicItemData.isExhausted(gear) && RunicItemData.isExhausted(out))
                    addPreviewFeedback(out, "warning.runic.this_will_exhaust");
            }
            if (purificationTarget != null) {
                CompoundTag tag = getRootCopy(out);
                tag.putString("preview_purification_target", purificationTarget.id());
                setRoot(out, tag);
            }
        }
        previewGear = gear.copy();
        previewInputs.clear();
        for (int i = 0; i < 16; i++) previewInputs.add(input.getItem(i).copy());
        previewPurificationTarget = purificationTarget;
        capacityData.set(0, net.revilodev.runic.runes.EnhancementCapacity.enabled() ? 1 : 0);
        ItemStack capacityItem = !out.isEmpty() && !isPreviewInvalid(out) ? out : gear;
        capacityData.set(1, net.revilodev.runic.runes.EnhancementCapacity.used(capacityItem));
        capacityData.set(2, net.revilodev.runic.runes.EnhancementCapacity.maximum(capacityItem));
        preview.setItem(0, out);
        broadcastChanges();
    }

    private void consumeEnhancement() {
        for (int i = 0; i < 16; i++) {
            ItemStack stack = input.getItem(i);
            if (!stack.isEmpty()) { stack.shrink(1); input.setItem(i, stack); }
        }
    }

    private void playUseSound() {
        this.access.execute((lvl, pos) ->
                lvl.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1f, 1f)
        );
    }

    private static ItemEnchantments getEnhancementEnchantments(ItemStack stack) {
        ItemEnchantments stored = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments direct = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        return !stored.isEmpty() ? stored : direct;
    }

    private static boolean isEnhancementItem(ItemStack stack) {
        return stack.getItem() instanceof RuneItem
                || stack.getItem() instanceof EtchingItem
                || stack.getItem() instanceof RelicItem;
    }

    private static boolean isEtching(ItemStack stack) {
        return stack.getItem() instanceof EtchingItem;
    }

    // checks whether inscription
    private static boolean isInscription(ItemStack stack) {
        return stack.is(ModItems.REPAIR_INSCRIPTION.get())
                || stack.is(ModItems.EXPANSION_INSCRIPTION.get())
                || stack.is(ModItems.NULLIFICATION_INSCRIPTION.get())
                || stack.is(ModItems.UPGRADE_INSCRIPTION.get())
                || stack.is(ModItems.REROLL_INSCRIPTION.get())
                || stack.is(ModItems.CURSED_INSCRIPTION.get())
                || stack.is(ModItems.WILD_INSCRIPTION.get())
                || stack.is(ModItems.EXTRACTION_INSCRIPTION.get())
                || stack.is(ModItems.RESONANCE_INSCRIPTION.get())
                || stack.is(ModItems.PURIFICATION_INSCRIPTION.get())
                || stack.is(ModItems.STABILIZATION_INSCRIPTION.get())
                || stack.is(ModItems.TEMPERING_INSCRIPTION.get())
                || stack.is(ModItems.RELIC_SOCKET_INSCRIPTION.get())
                || stack.is(ModItems.DISSONANT_INSCRIPTION.get());
    }

    private boolean anyAttrAtMax(ItemStack stack) {
        for (GearAttribute a : GearAttribute.values()) {
            if (GearAttributes.getLevel(stack, a) >= MAX_ATTR_LEVEL) return true;
        }
        return false;
    }

    private int effectiveCapacity(ItemStack stack) {
        if (!RuneSlots.enabled()) {
            return Integer.MAX_VALUE;
        }
        int cap = RuneSlots.capacity(stack);
        int neg = GearAttributes.getLevel(stack, GearAttribute.NEGATIVE);

        // negative gear lowers usable capacity
        return Math.max(0, cap - neg);
    }

    private int effectiveRemaining(ItemStack stack) {
        int cap = effectiveCapacity(stack);
        int used = RuneSlots.used(stack);
        return Math.max(0, cap - used);
    }

    private RuneStatType getEnhancementStatType(ItemStack enhancement) {
        RuneStats stats = RuneStats.get(enhancement);
        if (stats == null || stats.isEmpty()) return null;

        // stat runes only carry one stat
        for (RuneStatType t : stats.view().keySet()) return t;
        return null;
    }

    private boolean canApplyStatTo(ItemStack target, RuneStatType stat) {
        if (stat == null) return false;
        if (EnchantBlacklist.isStatBlacklisted(stat)) return false;

        RuneStats existing = RuneStats.get(target);
        if (existing.has(stat) && stat.cap() > 0 && existing.get(stat) >= stat.cap()) return false;

        EquipmentSlot armorSlot = RunicItemTargets.armorSlot(target);

        // stat gating follows the target item role
        return switch (stat) {
            case ATTACK_DAMAGE, ATTACK_SPEED, ATTACK_RANGE, SWEEPING_RANGE,
                 UNDEAD_DAMAGE, NETHER_DAMAGE,
                 STUN_CHANCE, FLAME_CHANCE, BLEEDING_CHANCE, SHOCKING_CHANCE,
                 POISON_CHANCE, WITHERING_CHANCE, WEAKENING_CHANCE,
                 FREEZING_CHANCE, LEECHING_CHANCE, FANGS ->
                    RunicItemTargets.isWeapon(target);

            case POWER, DRAW_SPEED, ABILITY_POWER ->
                    RunicItemTargets.isRangedWeapon(target);

            case MINING_SPEED ->
                    RunicItemTargets.isMiningTool(target);

            case MOVEMENT_SPEED ->
                    armorSlot == EquipmentSlot.FEET;

            case JUMP_HEIGHT ->
                    armorSlot == EquipmentSlot.LEGS;

            case HEALTH, RESISTANCE, FIRE_RESISTANCE, BLAST_RESISTANCE,
                 PROJECTILE_RESISTANCE, KNOCKBACK_RESISTANCE,
                 TOUGHNESS, STONE, AEGIS ->
                    armorSlot != null;

            case DURABILITY ->
                    target.isDamageableItem();

            default -> true;
        };
    }

    private int cappedDesiredEffectLevel(Holder<Enchantment> enchantment, int requestedLevel, boolean fromEtching) {
        int sourceCap = fromEtching ? RuneItem.EFFECT_LEVEL_ETCHING : RuneItem.EFFECT_LEVEL_RUNE;
        int cappedRequested = Math.max(1, Math.min(sourceCap, requestedLevel));
        return RuneItem.clampEffectLevel(enchantment, cappedRequested);
    }

    // checks whether it can apply any effect enchant
    private boolean canApplyAnyEffectEnchant(ItemStack target, ItemEnchantments enchants, boolean fromEtching) {
        if (enchants == null || enchants.isEmpty()) return false;

        ItemEnchantments current = target.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);

        for (Object2IntMap.Entry<Holder<Enchantment>> e : enchants.entrySet()) {
            Holder<Enchantment> h = e.getKey();
            if (!RuneItem.isEffectEnchantment(h)) continue;
            if (EnchantBlacklist.isBlacklisted(h)) continue;

            int desired = cappedDesiredEffectLevel(h, e.getIntValue(), fromEtching);
            int have = current.getLevel(h);
            if (have >= desired) continue;

            if (have == 0) {
                List<Holder<Enchantment>> existing = new ArrayList<>(current.keySet());
                if (!EnchantmentHelper.isEnchantmentCompatible(existing, h)) continue;
            }

            return true;
        }

        return false;
    }

    // checks whether it can apply nullification
    private boolean canApplyNullification(ItemStack target) {
        if (GearAttributes.has(target, GearAttribute.SEALED)) return false;

        boolean hasAnyEnchants =
                !target.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty()
                        || !target.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty();

        boolean hasUsedSlots = RuneSlots.used(target) > 0 || target.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);

        boolean hasAnyStats = false;
        RuneStats current = RuneStats.get(target);
        if (current != null && !current.isEmpty()) {
            for (float v : current.view().values()) {
                if (v != 0.0F) {
                    hasAnyStats = true;
                    break;
                }
            }
        }

        boolean hasSynergies = RunicConfig.nullificationInscriptionCanRemoveSynergies() && !RunicItemData.getSynergies(target).isEmpty();

        return hasAnyEnchants || hasUsedSlots || hasAnyStats || hasSynergies;
    }

    private boolean canApplyUpgrade(ItemStack target) {
        if (!target.isDamageableItem()) return false;

        RuneStats current = RuneStats.get(target);
        if (current == null || current.isEmpty()) return false;

        float curseMult = GearAttributes.cursedMultiplier(target);

        int max = target.getMaxDamage();
        int dmg = target.getDamageValue();
        int minRemaining = (int) Math.ceil(max * 0.25D);
        int maxCost = (max - minRemaining) - dmg;
        if (maxCost < 1) return false;

        for (Map.Entry<RuneStatType, Float> e : current.view().entrySet()) {
            RuneStatType t = e.getKey();
            float v = e.getValue();
            if (v <= 0.0F) continue;
            if (EnchantBlacklist.isStatBlacklisted(t)) continue;

            float cap = t.cap();
            if (cap <= 0.0F) continue;

            float capEff = cap * curseMult;
            int byCap = (int) Math.floor(capEff - v + 1e-6);
            int allowed = Math.min(10, Math.min(byCap, maxCost));
            if (allowed >= 1) return true;
        }

        return false;
    }

    private boolean canApplyRepair(ItemStack target) {
        if (!target.isDamageableItem()) return false;
        if (target.getMaxDamage() <= 1) return false;
        return RunicItemData.getCorruption(target) > 0;
    }

    private boolean canApplyExpansion(ItemStack target) {
        if (!RuneSlots.enabled()) return false;
        if (!target.isDamageableItem()) return false;
        return target.getMaxDamage() > 1;
    }

    private boolean canApplyReroll(ItemStack target) {
        if (GearAttributes.getLevel(target, GearAttribute.INSTABLE) >= MAX_ATTR_LEVEL) return false;

        RuneStats st = RuneStats.get(target);
        if (st == null || st.isEmpty()) return false;
        for (float v : st.view().values()) if (v != 0.0F) return true;
        return false;
    }

    private boolean canApplyCursed(ItemStack target) {
        if (GearAttributes.getLevel(target, GearAttribute.CURSED) >= MAX_ATTR_LEVEL) return false;
        RuneStats st = RuneStats.get(target);
        return st != null && !st.isEmpty();
    }

    private boolean canApplyWild(ItemStack target) {
        List<ResourceLocation> refs = new ArrayList<>(SynergyRegistry.EnhancementRefs.collectApplied(target));
        if (!RunicConfig.wildInscriptionCanMutateSynergies()) refs.removeIf(SynergyRegistry::isSynergy);
        return !refs.isEmpty();
    }

    private boolean canApplyExtraction(ItemStack target) {
        if (GearAttributes.has(target, GearAttribute.SEALED)) return false;
        return selectExtractionTarget(target) != null;
    }

    private boolean canApplyResonance(ItemStack target) {
        return !RunicItemData.isExhausted(target)
                && (!RuneSlots.enabled() || RuneSlots.capacity(target) > 0)
                && (RunicItemData.getSynergyPotential(target) < RunicConfig.maxSynergyPotential()
                || !SynergyRegistry.possibleSynergies(target).isEmpty());
    }

    private boolean canApplyPurification(ItemStack target) {
        return removableNegativeAttribute(target) != null;
    }

    private boolean canApplyStabilization(ItemStack target) {
        return GearAttributes.has(target, GearAttribute.INSTABLE);
    }

    private boolean canApplyTempering(ItemStack target) {
        return GearAttributes.getLevel(target, GearAttribute.REINFORCED) < MAX_ATTR_LEVEL;
    }

    private boolean canApplyRelicSocket(ItemStack target) {
        return !RunicItemData.hasRelicSocket(target);
    }

    private ItemStack computePreview(ItemStack gear, ItemStack enhancement) {
        if (gear.isEmpty() || enhancement.isEmpty()) return ItemStack.EMPTY;
        if (!isEnhancementItem(enhancement) && !isInscription(enhancement)) return ItemStack.EMPTY;
        if (enhancement.getItem() instanceof RelicItem) return computeRelicPreview(gear, enhancement);
        if (RunicItemData.isExhausted(gear)) return ItemStack.EMPTY;
        if (MythicRuneRegistry.isMythicRune(enhancement) && !RunicConfig.mythicRunesEnabled()) {
            return createInvalidPreview(gear, "message.runic.mythic_disabled");
        }
        if (MythicRuneRegistry.isMythicRune(enhancement) && GearAttributes.has(gear, GearAttribute.DISSONANT)) {
            return createInvalidPreview(gear, "message.runic.mythic_blocked_dissonant");
        }
        if (MythicRuneRegistry.isMythicRune(enhancement)) {
            ResourceLocation mythicId = MythicRuneRegistry.getItemRuneId(enhancement);
            if (mythicId != null && RunicItemData.hasMythicRune(gear, mythicId)) {
                return createInvalidPreview(gear, "message.runic.mythic_already_present");
            }
            if (mythicId != null && !MythicRuneRegistry.canApplyTo(gear, mythicId)) {
                return createInvalidPreview(gear, "message.runic.mythic_wrong_item");
            }
        }

        RuneSlots.syncUsedToContents(gear);

        ItemStack base = gear.copy();
        base.setCount(1);

        ItemStack out = gear.copy();
        out.setCount(1);

        if (enhancement.is(ModItems.REPAIR_INSCRIPTION.get())) {
            if (!canApplyRepair(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.EXPANSION_INSCRIPTION.get())) {
            if (!canApplyExpansion(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.NULLIFICATION_INSCRIPTION.get())) {
            if (!canApplyNullification(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.UPGRADE_INSCRIPTION.get())) {
            if (!canApplyUpgrade(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.REROLL_INSCRIPTION.get())) {
            if (!canApplyReroll(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.CURSED_INSCRIPTION.get())) {
            if (!canApplyCursed(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.WILD_INSCRIPTION.get())) {
            if (!canApplyWild(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.EXTRACTION_INSCRIPTION.get())) {
            if (!canApplyExtraction(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.RESONANCE_INSCRIPTION.get())) {
            if (!canApplyResonance(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.PURIFICATION_INSCRIPTION.get())) {
            if (!canApplyPurification(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.STABILIZATION_INSCRIPTION.get())) {
            if (!canApplyStabilization(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.TEMPERING_INSCRIPTION.get())) {
            if (!canApplyTempering(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.RELIC_SOCKET_INSCRIPTION.get())) {
            if (!canApplyRelicSocket(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else if (enhancement.is(ModItems.DISSONANT_INSCRIPTION.get())) {
            if (!canApplyDissonant(out)) return ItemStack.EMPTY;
            applyRuneOnTake(out, enhancement, true);
        } else {
            if (!isEnhancementItem(enhancement)) return ItemStack.EMPTY;
            if (MythicRuneRegistry.isMythicRune(enhancement)) {
                if (effectiveRemaining(out) <= 0) return ItemStack.EMPTY;
                applyRuneOnTake(out, enhancement, true);
                boolean unchanged = ItemStack.isSameItemSameComponents(base, out) && base.getDamageValue() == out.getDamageValue();
                if (unchanged) return ItemStack.EMPTY;
                writePreviewDelta(base, out);
                return out;
            }
            ResourceLocation synergyId = RuneItem.getItemSynergyId(enhancement);
            if (synergyId != null) {
                if (RunicItemData.hasSynergy(out, synergyId)) return ItemStack.EMPTY;
                if (!SynergyRegistry.canApplyTo(out, synergyId)) return ItemStack.EMPTY;
                applyRuneOnTake(out, enhancement, true);
                boolean unchanged = ItemStack.isSameItemSameComponents(base, out) && base.getDamageValue() == out.getDamageValue();
                if (unchanged) return ItemStack.EMPTY;
                writePreviewDelta(base, out);
                return out;
            }
            if (effectiveRemaining(out) <= 0) return ItemStack.EMPTY;

            RuneStats stats = RuneStats.get(enhancement);
            RuneStatType stat = (stats != null && !stats.isEmpty()) ? getEnhancementStatType(enhancement) : null;
            boolean statApplicable = stat != null && canApplyStatTo(out, stat);

            ItemEnchantments enchants = getEnhancementEnchantments(enhancement);
            boolean effectApplicable = canApplyAnyEffectEnchant(out, enchants, isEtching(enhancement));

            if (!statApplicable && !effectApplicable) return ItemStack.EMPTY;

            applyRuneOnTake(out, enhancement, true);
        }

        boolean unchanged = ItemStack.isSameItemSameComponents(base, out) && base.getDamageValue() == out.getDamageValue();
        if (unchanged) return ItemStack.EMPTY;

        writePreviewDelta(base, out);
        if (!RunicItemData.isExhausted(base) && RunicItemData.isExhausted(out)) {
            addPreviewFeedback(out, "warning.runic.this_will_exhaust");
        }
        return out;
    }

    private ItemStack computeRelicPreview(ItemStack gear, ItemStack relicStack) {
        ItemStack base = gear.copy();
        base.setCount(1);

        ResourceLocation relicId = RelicRegistry.relicItemId(relicStack);
        if (RunicItemData.isExhausted(gear)) {
            return createInvalidPreview(base, "message.runic.exhausted");
        }
        if (!RelicRegistry.supportsRunicModification(gear)) {
            return createInvalidPreview(base, "tooltip.runic.requires_empty_relic_socket");
        }
        if (!RunicItemData.hasRelicSocket(gear)) {
            return createInvalidPreview(base, "message.runic.no_relic_socket");
        }
        if (RunicItemData.hasRelic(gear)) {
            return createInvalidPreview(base, "message.runic.relic_socket_filled");
        }
        if (relicId == null || !RelicRegistry.canApplyTo(gear, relicId)) {
            return createInvalidPreview(base, "tooltip.runic.requires_empty_relic_socket");
        }

        ItemStack out = gear.copy();
        out.setCount(1);
        if (!applyRelic(out, relicId)) {
            return createInvalidPreview(base, "tooltip.runic.requires_empty_relic_socket");
        }

        writePreviewDelta(base, out);
        if (!RunicItemData.isExhausted(base) && RunicItemData.isExhausted(out)) {
            addPreviewFeedback(out, "warning.runic.this_will_exhaust");
        }
        return out;
    }

    private static CompoundTag getRootCopy(ItemStack stack) {
        CustomData cd = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return cd.copyTag();
    }

    private static void setRoot(ItemStack stack, CompoundTag root) {
        if (root == null || root.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
        else stack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    private static void stripPreviewDelta(ItemStack stack) {
        CompoundTag root = getRootCopy(stack);

        root.remove(PREVIEW_DELTA);
        root.remove(PREVIEW_INVALID);
        root.remove("preview_purification_target");

        if (root.contains(ROOT, Tag.TAG_COMPOUND)) {
            CompoundTag runic = root.getCompound(ROOT);
            runic.remove(PREVIEW_DELTA);
            if (runic.isEmpty()) root.remove(ROOT);
            else root.put(ROOT, runic);
        }

        setRoot(stack, root);
    }

    private boolean applyRelic(ItemStack target, ResourceLocation relicId) {
        RelicDefinition definition = RelicRegistry.get(relicId);
        if (definition == null || !RunicItemData.hasEmptyRelicSocket(target) || !definition.canApplyTo(target)) {
            return false;
        }

        RunicItemData.setRelic(target, relicId);
        RunicItemData.addCorruption(target, definition.corruptionValue());
        updateGlintAfter(target);
        return true;
    }

    // creates invalid preview
    private ItemStack createInvalidPreview(ItemStack base, String failureKey) {
        ItemStack preview = base.copy();
        CompoundTag delta = new CompoundTag();
        delta.putString("failure_key", failureKey);

        CompoundTag root = getRootCopy(preview);
        root.put(PREVIEW_DELTA, delta);
        root.putBoolean(PREVIEW_INVALID, true);

        CompoundTag runic = root.contains(ROOT, Tag.TAG_COMPOUND) ? root.getCompound(ROOT) : new CompoundTag();
        runic.put(PREVIEW_DELTA, delta);
        root.put(ROOT, runic);
        setRoot(preview, root);
        return preview;
    }

    private void addPreviewFeedback(ItemStack preview, String warningKey) {
        CompoundTag root = getRootCopy(preview);
        CompoundTag delta = root.contains(PREVIEW_DELTA, Tag.TAG_COMPOUND) ? root.getCompound(PREVIEW_DELTA) : new CompoundTag();
        delta.putString("warning_key", warningKey);
        root.put(PREVIEW_DELTA, delta);

        CompoundTag runic = root.contains(ROOT, Tag.TAG_COMPOUND) ? root.getCompound(ROOT) : new CompoundTag();
        runic.put(PREVIEW_DELTA, delta);
        root.put(ROOT, runic);
        setRoot(preview, root);
    }

    private boolean isPreviewInvalid(ItemStack preview) {
        return getRootCopy(preview).getBoolean(PREVIEW_INVALID);
    }

    private String getPreviewFailureKey(ItemStack preview) {
        CompoundTag root = getRootCopy(preview);
        if (!root.contains(PREVIEW_DELTA, Tag.TAG_COMPOUND)) {
            return null;
        }
        CompoundTag delta = root.getCompound(PREVIEW_DELTA);
        return delta.contains("failure_key", Tag.TAG_STRING) ? delta.getString("failure_key") : null;
    }

    private static void setLeechingSource(ItemStack stack, boolean fromEtching) {
        CompoundTag root = getRootCopy(stack);
        CompoundTag runic = root.contains(ROOT, Tag.TAG_COMPOUND) ? root.getCompound(ROOT) : new CompoundTag();
        runic.putBoolean(LEECHING_FROM_ETCHING, fromEtching);
        root.put(ROOT, runic);
        setRoot(stack, root);
    }

    private static void clearLeechingSource(ItemStack stack) {
        CompoundTag root = getRootCopy(stack);
        if (!root.contains(ROOT, Tag.TAG_COMPOUND)) {
            return;
        }
        CompoundTag runic = root.getCompound(ROOT);
        runic.remove(LEECHING_FROM_ETCHING);
        if (runic.isEmpty()) {
            root.remove(ROOT);
        } else {
            root.put(ROOT, runic);
        }
        setRoot(stack, root);
    }

    private void writePreviewDelta(ItemStack base, ItemStack out) {
        CompoundTag delta = new CompoundTag();

        if (out.isDamageableItem()) {
            int baseMax = base.getMaxDamage();
            int outMax = out.getMaxDamage();
            int baseRem = baseMax > 0 ? (baseMax - base.getDamageValue()) : 0;
            int outRem = outMax > 0 ? (outMax - out.getDamageValue()) : 0;

            int dMax = outMax - baseMax;
            int dRem = outRem - baseRem;

            if (dMax != 0) delta.putInt("dur_max", dMax);
            if (dRem != 0) delta.putInt("dur_rem", dRem);
        }

        RuneStats bStats = RuneStats.get(base);
        RuneStats oStats = RuneStats.get(out);

        EnumMap<RuneStatType, Float> bMap = new EnumMap<>(RuneStatType.class);
        EnumMap<RuneStatType, Float> oMap = new EnumMap<>(RuneStatType.class);

        if (bStats != null && !bStats.isEmpty()) bMap.putAll(bStats.view());
        if (oStats != null && !oStats.isEmpty()) oMap.putAll(oStats.view());

        CompoundTag statDelta = new CompoundTag();
        for (RuneStatType t : RuneStatType.values()) {
            float bv = bMap.getOrDefault(t, 0.0F);
            float ov = oMap.getOrDefault(t, 0.0F);
            float dv = ov - bv;
            if (Math.abs(dv) > 0.0001F) statDelta.putFloat(t.id(), dv);
        }
        if (!statDelta.isEmpty()) delta.put("rune_stats", statDelta);

        int baseCap = Math.max(0, RuneSlots.capacity(base) - GearAttributes.getLevel(base, GearAttribute.NEGATIVE));
        int outCap = Math.max(0, RuneSlots.capacity(out) - GearAttributes.getLevel(out, GearAttribute.NEGATIVE));
        int dCap = outCap - baseCap;
        if (dCap != 0) delta.putInt("slot_cap", dCap);

        int dUsed = RuneSlots.used(out) - RuneSlots.used(base);
        if (dUsed != 0) delta.putInt("slot_used", dUsed);
        if (dCap != 0 || dUsed != 0) {
            delta.putInt("slot_cap_result", outCap);
            delta.putInt("slot_used_result", RuneSlots.used(out));
        }

        int dCorruption = RunicItemData.getCorruption(out) - RunicItemData.getCorruption(base);
        if (dCorruption != 0) {
            delta.putInt("corruption", dCorruption);
            delta.putInt("corruption_result", RunicItemData.getCorruption(out));
        }
        delta.putString("corruption_band", RunicItemData.getCorruptionBand(out).id());
        if (RunicItemData.getCorruptionBand(out) == CorruptionBand.TAINTED) {
            delta.putBoolean("corruption_risk_negative", true);
        } else if (RunicItemData.getCorruptionBand(out) == CorruptionBand.CRITICAL) {
            delta.putBoolean("corruption_risk_negative", true);
        } else if (RunicItemData.getCorruptionBand(out) == CorruptionBand.CORRUPTED) {
            delta.putBoolean("corruption_risk_negative", true);
            delta.putBoolean("corruption_risk_positive", true);
        }

        int dPotential = RunicItemData.getSynergyPotential(out) - RunicItemData.getSynergyPotential(base);
        if (dPotential != 0) delta.putInt("synergy_potential", dPotential);

        int dSynergies = RunicItemData.getSynergies(out).size() - RunicItemData.getSynergies(base).size();
        if (dSynergies != 0) delta.putInt("synergies", dSynergies);

        if (RunicItemData.hasRelicSocket(out) != RunicItemData.hasRelicSocket(base)) {
            delta.putInt("relic_socket", RunicItemData.hasRelicSocket(out) ? 1 : -1);
        }
        if (!Objects.equals(RunicItemData.getRelicId(base), RunicItemData.getRelicId(out)) && RunicItemData.hasRelic(out)) {
            ResourceLocation relicId = RunicItemData.getRelicId(out);
            if (relicId != null) {
                delta.putString("relic_id", relicId.toString());
                RelicDefinition definition = RelicRegistry.get(relicId);
                if (definition != null) {
                    delta.putInt("relic_corruption", definition.corruptionValue());
                    delta.putDouble("relic_durability_use", definition.durabilityUseIncreasePercentValue());
                }
            }
        }
        List<ResourceLocation> baseMythics = RunicItemData.getMythicRunes(base);
        List<ResourceLocation> outMythics = RunicItemData.getMythicRunes(out);
        if (outMythics.size() > baseMythics.size()) {
            ResourceLocation added = outMythics.stream().filter(id -> !baseMythics.contains(id)).findFirst().orElse(null);
            if (added != null) {
                delta.putString("mythic_rune_id", added.toString());
            }
        }

        CompoundTag attrDelta = new CompoundTag();
        for (GearAttribute a : GearAttribute.values()) {
            int dv = GearAttributes.getLevel(out, a) - GearAttributes.getLevel(base, a);
            if (dv != 0) attrDelta.putInt(a.id(), dv);
        }
        if (!attrDelta.isEmpty()) delta.put("attrs", attrDelta);

        CompoundTag itemStats = computeItemStatsDelta(base, out);
        if (!itemStats.isEmpty()) delta.put("item_stats", itemStats);

        if (delta.isEmpty()) return;

        CompoundTag root = getRootCopy(out);

        root.put(PREVIEW_DELTA, delta);

        CompoundTag runic = root.contains(ROOT, Tag.TAG_COMPOUND) ? root.getCompound(ROOT) : new CompoundTag();
        runic.put(PREVIEW_DELTA, delta);
        root.put(ROOT, runic);

        setRoot(out, root);
    }

    private CompoundTag computeItemStatsDelta(ItemStack base, ItemStack out) {
        CompoundTag t = new CompoundTag();

        Item item = out.getItem();

        boolean isSword = item instanceof SwordItem;
        boolean isTrident = item instanceof TridentItem;
        boolean isBowLike = item instanceof BowItem || item instanceof CrossbowItem;
        boolean isMace = item instanceof MaceItem;

        boolean isWeapon =
                isSword ||
                        isMace ||
                        item instanceof AxeItem ||
                        isTrident ||
                        isBowLike;

        boolean isToolForMining =
                item instanceof PickaxeItem ||
                        item instanceof ShovelItem ||
                        item instanceof AxeItem ||
                        item instanceof HoeItem;

        boolean isArmor = item instanceof ArmorItem;

        if (isArmor) {
            ArmorItem armor = (ArmorItem) item;
            EquipmentSlot slot = armor.getEquipmentSlot();

            class ArmorVals {
                double armor = 0;
                double toughBase = 0;
                double toughMult = 0;
                double knockBase = 0;
                double knockMult = 0;
                double move = 0;
                double soul = 0;
                double healthBase = 0;
                double healthMult = 0;
            }

            ArmorVals b = new ArmorVals();
            ArmorVals o = new ArmorVals();

            base.forEachModifier(slot, (Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, AttributeModifier mod) -> {
                if (attr.is(Attributes.ARMOR)) b.armor += mod.amount();
                else if (attr.is(Attributes.ARMOR_TOUGHNESS)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) b.toughMult += mod.amount();
                    else b.toughBase += mod.amount();
                } else if (attr.is(Attributes.KNOCKBACK_RESISTANCE)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) b.knockMult += mod.amount();
                    else b.knockBase += mod.amount();
                } else if (attr.is(Attributes.MOVEMENT_SPEED)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) b.move += mod.amount() * 100.0;
                    else b.move += mod.amount();
                } else if (attr.is(Attributes.MOVEMENT_EFFICIENCY)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) b.soul += mod.amount() * 100.0;
                    else b.soul += mod.amount();
                } else if (attr.is(Attributes.MAX_HEALTH)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) b.healthMult += mod.amount();
                    else b.healthBase += mod.amount();
                }
            });

            out.forEachModifier(slot, (Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, AttributeModifier mod) -> {
                if (attr.is(Attributes.ARMOR)) o.armor += mod.amount();
                else if (attr.is(Attributes.ARMOR_TOUGHNESS)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) o.toughMult += mod.amount();
                    else o.toughBase += mod.amount();
                } else if (attr.is(Attributes.KNOCKBACK_RESISTANCE)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) o.knockMult += mod.amount();
                    else o.knockBase += mod.amount();
                } else if (attr.is(Attributes.MOVEMENT_SPEED)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) o.move += mod.amount() * 100.0;
                    else o.move += mod.amount();
                } else if (attr.is(Attributes.MOVEMENT_EFFICIENCY)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) o.soul += mod.amount() * 100.0;
                    else o.soul += mod.amount();
                } else if (attr.is(Attributes.MAX_HEALTH)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) o.healthMult += mod.amount();
                    else o.healthBase += mod.amount();
                }
            });

            double bTough = b.toughBase * (1.0 + b.toughMult);
            double oTough = o.toughBase * (1.0 + o.toughMult);

            double bKnock = b.knockBase * (1.0 + b.knockMult);
            double oKnock = o.knockBase * (1.0 + o.knockMult);

            double bHealth = b.healthBase * (1.0 + b.healthMult);
            double oHealth = o.healthBase * (1.0 + o.healthMult);

            putDelta(t, "armor", o.armor - b.armor);
            putDelta(t, "toughness", oTough - bTough);
            putDelta(t, "knockback_resistance", oKnock - bKnock);
            putDelta(t, "max_health", oHealth - bHealth);
            putDelta(t, "movement_speed", o.move - b.move);
            putDelta(t, "movement_efficiency", o.soul - b.soul);

            return t;
        }

        if (isWeapon) {
            class WeaponVals {
                double baseDmg = 0.0;
                double dmgMult = 0.0;
                double baseSpd = 0.0;
                double spdMult = 0.0;

                double damage() { return baseDmg * (1.0 + dmgMult); }
                double speed() { return (baseSpd + 4.0) * (1.0 + spdMult); }
            }

            WeaponVals b = new WeaponVals();
            WeaponVals o = new WeaponVals();

            base.forEachModifier(EquipmentSlot.MAINHAND, (Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, AttributeModifier mod) -> {
                if (attr.is(Attributes.ATTACK_DAMAGE)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) b.dmgMult += mod.amount();
                    else b.baseDmg += mod.amount();
                } else if (attr.is(Attributes.ATTACK_SPEED)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) b.spdMult += mod.amount();
                    else b.baseSpd += mod.amount();
                }
            });

            out.forEachModifier(EquipmentSlot.MAINHAND, (Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, AttributeModifier mod) -> {
                if (attr.is(Attributes.ATTACK_DAMAGE)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) o.dmgMult += mod.amount();
                    else o.baseDmg += mod.amount();
                } else if (attr.is(Attributes.ATTACK_SPEED)) {
                    if (mod.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) o.spdMult += mod.amount();
                    else o.baseSpd += mod.amount();
                }
            });

            double bDmg = b.damage();
            double oDmg = o.damage();
            double bSpd = b.speed();
            double oSpd = o.speed();

            putDelta(t, "attack_damage", oDmg - bDmg);
            putDelta(t, "attack_speed", oSpd - bSpd);

            double baseRange = 3.0;

            RuneStats brs = RuneItem.getRolledStatsForTooltip(base);
            RuneStats ors = RuneItem.getRolledStatsForTooltip(out);

            float bRangePct = brs != null ? brs.get(RuneStatType.ATTACK_RANGE) : 0.0F;
            float oRangePct = ors != null ? ors.get(RuneStatType.ATTACK_RANGE) : 0.0F;

            double bRange = baseRange * (1.0 + (bRangePct / 100.0));
            double oRange = baseRange * (1.0 + (oRangePct / 100.0));

            putDelta(t, "range", oRange - bRange);

            if (isBowLike) {
                float bDrawPct = brs != null ? brs.get(RuneStatType.DRAW_SPEED) : 0.0F;
                float oDrawPct = ors != null ? ors.get(RuneStatType.DRAW_SPEED) : 0.0F;

                float bPowerPct = brs != null ? brs.get(RuneStatType.POWER) : 0.0F;
                float oPowerPct = ors != null ? ors.get(RuneStatType.POWER) : 0.0F;

                double baseDraw = 1.0;
                double basePower = 1.0;

                double bDraw = baseDraw * (1.0 + (bDrawPct / 100.0));
                double oDraw = baseDraw * (1.0 + (oDrawPct / 100.0));

                double bPow = basePower * (1.0 + (bPowerPct / 100.0));
                double oPow = basePower * (1.0 + (oPowerPct / 100.0));

                putDelta(t, "draw_speed", oDraw - bDraw);
                putDelta(t, "power", oPow - bPow);
            }

            return t;
        }

        if (isToolForMining && !(item instanceof BowItem) && !(item instanceof CrossbowItem)) {
            double bBase;
            if (item instanceof PickaxeItem) bBase = base.getDestroySpeed(Blocks.STONE.defaultBlockState());
            else if (item instanceof ShovelItem) bBase = base.getDestroySpeed(Blocks.DIRT.defaultBlockState());
            else if (item instanceof AxeItem) bBase = base.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState());
            else if (item instanceof HoeItem) bBase = base.getDestroySpeed(Blocks.WHEAT.defaultBlockState());
            else bBase = base.getDestroySpeed(Blocks.STONE.defaultBlockState());

            double oBase;
            if (item instanceof PickaxeItem) oBase = out.getDestroySpeed(Blocks.STONE.defaultBlockState());
            else if (item instanceof ShovelItem) oBase = out.getDestroySpeed(Blocks.DIRT.defaultBlockState());
            else if (item instanceof AxeItem) oBase = out.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState());
            else if (item instanceof HoeItem) oBase = out.getDestroySpeed(Blocks.WHEAT.defaultBlockState());
            else oBase = out.getDestroySpeed(Blocks.STONE.defaultBlockState());

            RuneStats brs = RuneItem.getRolledStatsForTooltip(base);
            RuneStats ors = RuneItem.getRolledStatsForTooltip(out);

            float bPct = brs != null ? brs.get(RuneStatType.MINING_SPEED) : 0.0F;
            float oPct = ors != null ? ors.get(RuneStatType.MINING_SPEED) : 0.0F;

            double bFinal = bBase * (1.0 + (bPct / 100.0));
            double oFinal = oBase * (1.0 + (oPct / 100.0));

            putDelta(t, "block_break_speed", oFinal - bFinal);
        }

        return t;
    }

    private static void putDelta(CompoundTag tag, String key, double delta) {
        if (Math.abs(delta) > 1e-6) tag.putDouble(key, delta);
    }

    private static boolean reduceMaxDurability(ItemStack stack, double fraction) {
        if (!stack.isDamageableItem()) return false;

        int max = stack.getMaxDamage();
        if (max <= 1) return false;

        int newMax = (int) Math.floor(max * (1.0D - fraction));
        if (newMax >= max) newMax = max - 1;
        if (newMax < 1) newMax = 1;

        if (newMax == max) return false;

        stack.set(DataComponents.MAX_DAMAGE, newMax);

        int dmg = stack.getDamageValue();
        if (dmg >= newMax) stack.set(DataComponents.DAMAGE, newMax - 1);

        return true;
    }

    private static boolean reduceMaxDurabilityPercent(ItemStack stack, double percent) {
        return reduceMaxDurability(stack, Math.max(0.0D, percent) / 100.0D);
    }

    private static void addInscriptionCorruption(ItemStack stack, int amount) {
        int adjusted = Math.max(0, amount);
        int tempered = GearAttributes.getLevel(stack, GearAttribute.TEMPERED);
        if (tempered > 0) {
            double reduction = (RunicConfig.temperedInscriptionCorruptionReductionPercent() / 100.0D) * tempered;
            adjusted = Math.max(0, (int) Math.round(adjusted * Math.max(0.0D, 1.0D - reduction)));
        }
        RunicItemData.addCorruption(stack, adjusted);
    }

    private void updateGlintAfter(ItemStack stack) {
        RuneStats stats = RuneStats.get(stack);
        ItemEnchantments ex = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if ((stats == null || stats.isEmpty())
                && ex.isEmpty()
                && RunicItemData.getSynergies(stack).isEmpty()
                && RunicItemData.getMythicRunes(stack).isEmpty()
                && !RunicItemData.hasRelic(stack)) {
            stack.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        }
    }

    private void applyNullification(ItemStack taken) {
        taken.remove(DataComponents.ENCHANTMENTS);
        taken.remove(DataComponents.STORED_ENCHANTMENTS);
        taken.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);

        RuneStats.set(taken, RuneStats.empty());
        if (RunicConfig.nullificationInscriptionCanRemoveSynergies()) {
            RunicItemData.clearSynergies(taken);
        }
        clearLeechingSource(taken);
        RuneSlots.syncUsedToContents(taken);
        taken.set(ModDataComponents.RUNE_SLOTS_USED.get(), Math.min(RuneSlots.used(taken), RuneSlots.countAppliedEnhancements(taken)));
        if (RunicConfig.nullificationInscriptionRemovesSlot()) {
            RuneSlots.removeOneSlot(taken);
        }

        updateGlintAfter(taken);
    }

    private void applyExpansion(ItemStack taken) {
        RuneSlots.addOneSlot(taken);
        RuneSlots.incrementExpansion(taken);
    }

    private void applyCursedDelta(ItemStack stack, int deltaLevels) {
        if (deltaLevels <= 0) return;

        RuneStats st = RuneStats.get(stack);
        if (st != null && !st.isEmpty()) {
            float mult = (float) Math.pow(0.95D, deltaLevels);
            EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
            map.putAll(st.view());
            for (Map.Entry<RuneStatType, Float> e : map.entrySet()) {
                float v = e.getValue();
                if (v != 0.0F) map.put(e.getKey(), v * mult);
            }
            RuneStats.set(stack, new RuneStats(map));
        }

        int cursed = GearAttributes.getLevel(stack, GearAttribute.CURSED);
        GearAttributes.setCursedAppliedLevel(stack, cursed);
        updateGlintAfter(stack);
    }

    private int instableShift(ItemStack stack) {
        int lvl = GearAttributes.getLevel(stack, GearAttribute.INSTABLE);
        return Math.max(0, lvl) * 2;
    }

    public int instableShiftForPreview(ItemStack stack) {
        return instableShift(stack);
    }

    private float rollBaseStat(RuneStatType type, boolean etching, int instableShift) {
        float min = etching ? type.etchingMinPercent() : type.minPercent();
        float max = etching ? type.etchingMaxPercent() : type.maxPercent();

        float minAdj = Math.max(0.0F, min - instableShift);
        float maxAdj = Math.max(minAdj, max - instableShift);

        if (Math.abs(minAdj - maxAdj) < 0.0001F) return minAdj;
        float step = Math.max(0.1F, type.rollStep());
        float span = maxAdj - minAdj;
        int steps = Math.max(1, (int) Math.floor(span / step + 0.0001F));
        float value = minAdj + RNG.nextInt(steps + 1) * step;
        return Math.min(maxAdj, value);
    }

    private float powerAdjusted(ItemStack stack, float value) {
        return value * GearAttributes.enhancementMultiplier(stack);
    }

    public float powerMultiplierForPreview(ItemStack stack) {
        return GearAttributes.enhancementMultiplier(stack);
    }

    private boolean applyUpgrade(ItemStack taken) {
        RuneStats st = RuneStats.get(taken);
        if (st == null || st.isEmpty()) return false;

        float curseMult = GearAttributes.cursedMultiplier(taken);

        List<RuneStatType> candidates = new ArrayList<>();
        Map<RuneStatType, Integer> allowed = new EnumMap<>(RuneStatType.class);

        for (Map.Entry<RuneStatType, Float> e : st.view().entrySet()) {
            RuneStatType t = e.getKey();
            float v = e.getValue();
            if (v <= 0.0F) continue;
            if (EnchantBlacklist.isStatBlacklisted(t)) continue;

            float cap = t.cap();
            if (cap <= 0.0F) continue;

            float capEff = cap * curseMult;
            int byCap = (int) Math.floor(capEff - v + 1e-6);
            int a = Math.min(10, byCap);
            if (a >= 1) {
                candidates.add(t);
                allowed.put(t, a);
            }
        }

        if (candidates.isEmpty()) return false;

        RuneStatType chosen = candidates.get(RNG.nextInt(candidates.size()));
        int maxInc = allowed.getOrDefault(chosen, 0);
        if (maxInc < 1) return false;

        int inc = Math.max(1, Math.min(maxInc, (int) Math.round(RunicConfig.upgradeInscriptionStatIncreasePercent())));

        EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
        map.putAll(st.view());

        float cur = map.getOrDefault(chosen, 0.0F);
        map.put(chosen, cur + inc);

        RuneStats.set(taken, new RuneStats(map));
        taken.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        GearAttributes.addLevel(taken, GearAttribute.OVERFORGED, 1);

        updateGlintAfter(taken);
        return true;
    }

    private boolean applyReroll(ItemStack taken) {
        RuneStats st = RuneStats.get(taken);
        if (st == null || st.isEmpty()) return false;

        List<RuneStatType> options = new ArrayList<>();
        for (Map.Entry<RuneStatType, Float> e : st.view().entrySet()) {
            if (e.getValue() != 0.0F) options.add(e.getKey());
        }
        if (options.isEmpty()) return false;

        RuneStatType chosen = options.get(RNG.nextInt(options.size()));
        float oldValue = st.get(chosen);
        int shift = instableShift(taken);
        float base = rollBaseStat(chosen, false, shift);
        float val = powerAdjusted(taken, base);

        if (Math.abs(val - oldValue) < 0.0001F) return false;

        EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
        map.putAll(st.view());
        map.put(chosen, val);

        RuneStats.set(taken, new RuneStats(map));
        taken.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        if (RunicConfig.rerollInscriptionAddUnstableOnHigherRoll() && val > oldValue) {
            GearAttributes.addLevel(taken, GearAttribute.INSTABLE, 1);
        }

        updateGlintAfter(taken);
        return true;
    }

    private boolean applyCursedInscription(ItemStack taken) {
        if (GearAttributes.getLevel(taken, GearAttribute.CURSED) >= MAX_ATTR_LEVEL) return false;

        RuneStats st = RuneStats.get(taken);

        boolean canOver = false;
        if (st != null && !st.isEmpty()) {
            for (Map.Entry<RuneStatType, Float> e : st.view().entrySet()) {
                if (e.getValue() == 0.0F) continue;
                if (e.getKey().cap() > 0.0F) {
                    canOver = true;
                    break;
                }
            }
        }

        float overChance = GearAttributes.nextCurseChance(taken, (float) RunicConfig.cursedInscriptionSuccessChance());
        if (canOver && RNG.nextFloat() < overChance) {
            List<RuneStatType> opts = new ArrayList<>();
            for (Map.Entry<RuneStatType, Float> e : st.view().entrySet()) {
                if (e.getValue() == 0.0F) continue;
                if (e.getKey().cap() > 0.0F) opts.add(e.getKey());
            }
            if (opts.isEmpty()) return false;

            RuneStatType chosen = opts.get(RNG.nextInt(opts.size()));
            float cur = st.get(chosen);
            float val = cur + (float) RunicConfig.cursedInscriptionOverupgradePercent();

            EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
            map.putAll(st.view());
            map.put(chosen, val);

            RuneStats.set(taken, new RuneStats(map));
            taken.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            GearAttributes.addLevel(taken, GearAttribute.OVERFORGED, 1);
            GearAttributes.addLevel(taken, GearAttribute.CURSED, 1);

            updateGlintAfter(taken);
            return true;
        } else {
            int before = GearAttributes.getLevel(taken, GearAttribute.CURSED);
            if (before >= MAX_ATTR_LEVEL) return false;

            GearAttributes.addLevel(taken, GearAttribute.CURSED, 1);
            applyCursedDelta(taken, 1);
            GearAttributes.setCursedAppliedLevel(taken, Math.min(MAX_ATTR_LEVEL, before + 1));
            if (RunicConfig.cursedInscriptionFailureAddsBrittle()) {
                GearAttributes.addLevel(taken, GearAttribute.BRITTLE, 1);
            }
            return true;
        }
    }

    private boolean applyWild(ItemStack taken) {
        if (!mutateOneEnhancement(taken)) return false;
        GearAttributes.addLevel(taken, GearAttribute.CHAOTIC, 1);
        updateGlintAfter(taken);
        return true;
    }

    public static List<GearAttribute> purificationTargets(ItemStack stack) {
        return PURIFIABLE_ATTRIBUTES.stream().filter(attr -> GearAttributes.has(stack, attr)).toList();
    }

    public GearAttribute selectedPurificationTarget() {
        String id = getRootCopy(getPreviewStack()).getString("preview_purification_target");
        return PURIFIABLE_ATTRIBUTES.stream().filter(attr -> attr.id().equals(id)).findFirst().orElse(null);
    }

    private GearAttribute removableNegativeAttribute(ItemStack stack) {
        List<GearAttribute> targets = purificationTargets(stack);
        return targets.contains(purificationTarget) ? purificationTarget : targets.stream().findFirst().orElse(null);
    }

    private boolean applyPurification(ItemStack taken) {
        GearAttribute attr = removableNegativeAttribute(taken);
        if (attr == null) return false;
        GearAttributes.addLevel(taken, attr, -1);
        if (taken.isDamageableItem() && this.level.random.nextDouble() < RunicConfig.purificationInscriptionDurabilityLossChance()) {
            reduceMaxDurabilityPercent(taken, RunicConfig.purificationInscriptionMaxDurabilityLossPercent());
        }
        updateGlintAfter(taken);
        return true;
    }

    private boolean applyStabilization(ItemStack taken) {
        if (!GearAttributes.has(taken, GearAttribute.INSTABLE)) return false;
        GearAttributes.addLevel(taken, GearAttribute.INSTABLE, -1);
        if (RunicConfig.stabilizationInscriptionAddsBrittle()) {
            GearAttributes.addLevel(taken, GearAttribute.BRITTLE, 1);
        }
        updateGlintAfter(taken);
        return true;
    }

    private boolean applyTempering(ItemStack taken) {
        if (GearAttributes.getLevel(taken, GearAttribute.REINFORCED) >= MAX_ATTR_LEVEL) return false;
        GearAttributes.addLevel(taken, GearAttribute.REINFORCED, 1);
        updateGlintAfter(taken);
        return true;
    }

    private boolean applyRelicSocket(ItemStack taken) {
        if (RunicItemData.hasRelicSocket(taken)) return false;
        RunicItemData.setRelicSocket(taken, true);
        if (RunicConfig.relicSocketInscriptionAddsBrittle()) {
            GearAttributes.addLevel(taken, GearAttribute.BRITTLE, 1);
        }
        updateGlintAfter(taken);
        return true;
    }

    private boolean canApplyDissonant(ItemStack target) {
        return target != null && !target.isEmpty() && !GearAttributes.has(target, GearAttribute.DISSONANT);
    }

    private boolean applyDissonant(ItemStack taken) {
        if (!canApplyDissonant(taken)) return false;
        RunicItemData.setCorruption(taken, 0);
        RunicItemData.setSynergyPotential(taken, 0);
        RunicItemData.clearSynergies(taken);
        RunicItemData.clearMythicRunes(taken);
        clearDissonantConditions(taken);
        GearAttributes.addLevel(taken, GearAttribute.DISSONANT, 1);
        RuneSlots.syncUsedToContents(taken);
        updateGlintAfter(taken);
        return true;
    }

    // clears dissonant conditions
    private void clearDissonantConditions(ItemStack stack) {
        for (GearAttribute attribute : List.of(
                GearAttribute.CURSED,
                GearAttribute.INSTABLE,
                GearAttribute.NEGATIVE,
                GearAttribute.BRITTLE,
                GearAttribute.FRACTURED,
                GearAttribute.EXHAUSTED,
                GearAttribute.OVERFORGED,
                GearAttribute.CHAOTIC
        )) {
            int level = GearAttributes.getLevel(stack, attribute);
            if (level > 0) {
                GearAttributes.addLevel(stack, attribute, -level);
            }
        }
        GearAttributes.setCursedAppliedLevel(stack, 0);
    }

    private boolean mutateOneEnhancement(ItemStack taken) {
        List<ResourceLocation> refs = new ArrayList<>(SynergyRegistry.EnhancementRefs.collectApplied(taken));
        if (!RunicConfig.wildInscriptionCanMutateSynergies()) {
            refs.removeIf(SynergyRegistry::isSynergy);
        }
        Collections.shuffle(refs, RNG);

        for (ResourceLocation ref : refs) {
            EnhancementCategory category = EnhancementCategory.getCategory(ref);
            ResourceLocation replacement = randomReplacement(ref, category);
            if (replacement == null) continue;

            removeEnhancement(taken, ref);
            if (replacement.getNamespace().equals(RunicMod.MOD_ID) && replacement.getPath().startsWith("stat/")) {
                RuneStatType stat = RuneStatType.byId(replacement.getPath().substring("stat/".length()));
                if (stat == null || RuneStats.get(taken).has(stat) || !canApplyStatTo(taken, stat)) continue;
                EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
                RuneStats current = RuneStats.get(taken);
                if (current != null && !current.isEmpty()) map.putAll(current.view());
                map.put(stat, powerAdjusted(taken, rollBaseStat(stat, false, instableShift(taken))));
                RuneStats.set(taken, new RuneStats(map));
                taken.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                return true;
            }

            if (SynergyRegistry.isSynergy(replacement)) {
                RunicItemData.addSynergy(taken, replacement);
                taken.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                return true;
            }

            if (addEffectById(taken, replacement, false)) {
                taken.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                return true;
            }
        }
        return false;
    }

    // chooses random replacement
    private ResourceLocation randomReplacement(ResourceLocation original, EnhancementCategory category) {
        List<ResourceLocation> candidates = new ArrayList<>();
        for (RuneStatType stat : RuneStatType.values()) {
            if (EnchantBlacklist.isStatBlacklisted(stat)) continue;
            ResourceLocation id = SynergyRegistry.statId(stat);
            if (!id.equals(original) && EnhancementCategory.getCategory(id) == category) candidates.add(id);
        }
        for (ResourceLocation id : RuneItem.allowedEffectIds()) {
            if (id.equals(original)) continue;
            if (EnchantBlacklist.isBlacklisted(id)) continue;
            if (EnhancementCategory.getCategory(id) == EnhancementCategory.FORBIDDEN && category != EnhancementCategory.FORBIDDEN) continue;
            if (EnhancementCategory.getCategory(id) == category) candidates.add(id);
        }
        if (RunicConfig.wildInscriptionCanMutateSynergies()) {
            for (ResourceLocation id : RunicItemData.getSynergies(getGearStack())) {
                if (!id.equals(original) && SynergyRegistry.isSynergy(id)) candidates.add(id);
            }
        }
        if (candidates.isEmpty()) return null;
        return candidates.get(this.level.random.nextInt(candidates.size()));
    }

    private boolean addEffectById(ItemStack target, ResourceLocation id, boolean fromEtching) {
        var registry = this.level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> holder = registry.getHolder(ResourceKey.create(Registries.ENCHANTMENT, id)).orElse(null);
        if (holder == null || EnchantBlacklist.isBlacklisted(holder)) return false;
        ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(target.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        if (mut.getLevel(holder) > 0) return false;
        List<Holder<Enchantment>> existing = new ArrayList<>(mut.keySet());
        if (!EnchantmentHelper.isEnchantmentCompatible(existing, holder)) return false;
        mut.set(holder, cappedDesiredEffectLevel(holder, fromEtching ? RuneItem.EFFECT_LEVEL_ETCHING : RuneItem.EFFECT_LEVEL_RUNE, fromEtching));
        target.set(DataComponents.ENCHANTMENTS, mut.toImmutable());
        return true;
    }

    private static final class ExtractionTarget {
        final RuneStatType stat;
        final Holder<Enchantment> enchant;
        final ResourceLocation synergy;
        final int level;

        ExtractionTarget(RuneStatType stat, Holder<Enchantment> enchant, int level) {
            this(stat, enchant, null, level);
        }

        ExtractionTarget(RuneStatType stat, Holder<Enchantment> enchant, ResourceLocation synergy, int level) {
            this.stat = stat;
            this.enchant = enchant;
            this.synergy = synergy;
            this.level = level;
        }

        boolean isStat() {
            return stat != null;
        }

        boolean isEnchant() {
            return enchant != null && level > 0;
        }

        boolean isSynergy() {
            return synergy != null;
        }
    }

    private ExtractionTarget selectExtractionTarget(ItemStack stack) {
        ItemEnchantments ex = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (!ex.isEmpty()) {
            for (Object2IntMap.Entry<Holder<Enchantment>> e : ex.entrySet()) {
                if (!RunicConfig.extractionInscriptionCanExtractMythic()
                        && EnhancementRarities.get(e.getKey()) == EnhancementRarity.MYTHIC) continue;
                if (e.getIntValue() > 0) return new ExtractionTarget(null, e.getKey(), e.getIntValue());
            }
        }

        RuneStats st = RuneStats.get(stack);
        if (st != null && !st.isEmpty()) {
            for (RuneStatType t : RuneStatType.values()) {
                float v = st.get(t);
                if (!RunicConfig.extractionInscriptionCanExtractMythic()
                        && EnhancementRarities.getStat(t.id()) == EnhancementRarity.MYTHIC) continue;
                if (v != 0.0F) return new ExtractionTarget(t, null, 0);
            }
        }

        if (RunicConfig.extractionInscriptionCanExtractSynergies()) {
            for (ResourceLocation id : RunicItemData.getSynergies(stack)) {
                return new ExtractionTarget(null, null, id, 0);
            }
        }

        return null;
    }

    private boolean applyExtraction(ItemStack taken) {
        if (GearAttributes.has(taken, GearAttribute.SEALED)) return false;

        ExtractionTarget t = selectExtractionTarget(taken);
        if (t == null) return false;

        if (t.isEnchant()) {
            ItemEnchantments ex = taken.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
            ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            for (Object2IntMap.Entry<Holder<Enchantment>> e : ex.entrySet()) {
                if (e.getKey().equals(t.enchant)) continue;
                if (e.getIntValue() > 0) mut.set(e.getKey(), e.getIntValue());
            }
            ItemEnchantments out = mut.toImmutable();
            if (out.isEmpty()) taken.remove(DataComponents.ENCHANTMENTS);
            else taken.set(DataComponents.ENCHANTMENTS, out);
        } else if (t.isStat()) {
            RuneStats st = RuneStats.get(taken);
            if (st != null && !st.isEmpty()) {
                EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
                map.putAll(st.view());
                map.remove(t.stat);
                RuneStats.set(taken, map.isEmpty() ? RuneStats.empty() : new RuneStats(map));
                if (t.stat == RuneStatType.LEECHING_CHANCE) {
                    clearLeechingSource(taken);
                }
            }
        } else if (t.isSynergy()) {
            RunicItemData.removeSynergy(taken, t.synergy);
        }

        GearAttributes.addLevel(taken, GearAttribute.SEALED, 1);
        updateGlintAfter(taken);
        return true;
    }

    private ItemStack createExtractionEtching(ItemStack gear) {
        ExtractionTarget t = selectExtractionTarget(gear);
        if (t == null) return ItemStack.EMPTY;

        ItemStack out = new ItemStack(ModItems.ETCHING.get());

        if (t.isEnchant()) {
            ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            int extractedLevel = RuneItem.isEffectEnchantment(t.enchant)
                    ? RuneItem.forcedEtchingEffectLevel(t.enchant)
                    : Math.max(1, t.level);
            mut.set(t.enchant, extractedLevel);
            out.set(DataComponents.STORED_ENCHANTMENTS, mut.toImmutable());
            return out;
        }

        if (t.isStat()) {
            EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
            map.put(t.stat, 1.0F);
            RuneStats.set(out, new RuneStats(map));
            return out;
        }

        if (t.isSynergy()) {
            RunicItemData.addSynergy(out, t.synergy);
            return out;
        }

        return ItemStack.EMPTY;
    }

    private void applyRuneOnTake(ItemStack taken, ItemStack enhancement, boolean rollSynergies) {
        if (RunicItemData.isExhausted(taken)) return;

        if (enhancement.getItem() instanceof RelicItem) {
            ResourceLocation relicId = RelicRegistry.relicItemId(enhancement);
            applyRelic(taken, relicId);
            return;
        }

        if (enhancement.is(ModItems.REPAIR_INSCRIPTION.get())) {
            if (!canApplyRepair(taken)) return;
            if (!reduceMaxDurabilityPercent(taken, RunicConfig.restorationInscriptionMaxDurabilityLossPercent())) return;
            RunicItemData.addCorruption(taken, -RunicConfig.restorationInscriptionCorruptionReduction());
            if (RunicConfig.restorationInscriptionAddsBrittle()) {
                GearAttributes.addLevel(taken, GearAttribute.BRITTLE, 1);
            }
            updateGlintAfter(taken);
            return;
        }

        if (enhancement.is(ModItems.EXPANSION_INSCRIPTION.get())) {
            if (!canApplyExpansion(taken)) return;
            GearAttributes.addLevel(taken, GearAttribute.BRITTLE, 1);
            applyExpansion(taken);
            addInscriptionCorruption(taken, RunicConfig.expansionInscriptionCorruption());
            updateGlintAfter(taken);
            return;
        }

        if (enhancement.is(ModItems.NULLIFICATION_INSCRIPTION.get())) {
            if (!canApplyNullification(taken)) return;

            applyNullification(taken);
            addInscriptionCorruption(taken, RunicConfig.nullificationInscriptionCorruption());
            updateGlintAfter(taken);
            return;
        }

        if (enhancement.is(ModItems.UPGRADE_INSCRIPTION.get())) {
            boolean alreadyOverforged = GearAttributes.has(taken, GearAttribute.OVERFORGED);
            if (applyUpgrade(taken)) {
                addInscriptionCorruption(taken, RunicConfig.upgradeInscriptionCorruption());
                if (alreadyOverforged) addInscriptionCorruption(taken, RunicConfig.upgradeInscriptionExtraCorruptionIfOverforged());
                updateGlintAfter(taken);
            }
            return;
        }

        if (enhancement.is(ModItems.REROLL_INSCRIPTION.get())) {
            if (applyReroll(taken)) addInscriptionCorruption(taken, RunicConfig.rerollInscriptionCorruption());
            return;
        }

        if (enhancement.is(ModItems.CURSED_INSCRIPTION.get())) {
            if (applyCursedInscription(taken)) addInscriptionCorruption(taken, RunicConfig.cursedInscriptionCorruption());
            return;
        }

        if (enhancement.is(ModItems.WILD_INSCRIPTION.get())) {
            if (applyWild(taken)) addInscriptionCorruption(taken, RunicConfig.wildInscriptionCorruption());
            return;
        }

        if (enhancement.is(ModItems.EXTRACTION_INSCRIPTION.get())) {
            if (applyExtraction(taken)) addInscriptionCorruption(taken, RunicConfig.extractionInscriptionCorruption());
            return;
        }

        if (enhancement.is(ModItems.RESONANCE_INSCRIPTION.get())) {
            if (!canApplyResonance(taken)) return;
            if (RunicItemData.getSynergyPotential(taken) < RunicConfig.maxSynergyPotential()) {
                RunicItemData.addSynergyPotential(taken, 1);
            }
            GearAttributes.addLevel(taken, GearAttribute.FRACTURED, 1);
            RunicItemData.addCorruption(taken, RunicConfig.resonanceInscriptionCorruption());
            tryApplyResonanceSynergy(taken);
            updateGlintAfter(taken);
            return;
        }

        if (enhancement.is(ModItems.PURIFICATION_INSCRIPTION.get())) {
            if (applyPurification(taken)) addInscriptionCorruption(taken, RunicConfig.purificationInscriptionCorruption());
            return;
        }

        if (enhancement.is(ModItems.STABILIZATION_INSCRIPTION.get())) {
            if (applyStabilization(taken)) addInscriptionCorruption(taken, RunicConfig.stabilizationInscriptionCorruption());
            return;
        }

        if (enhancement.is(ModItems.TEMPERING_INSCRIPTION.get())) {
            if (applyTempering(taken)) addInscriptionCorruption(taken, RunicConfig.temperingInscriptionCorruption());
            return;
        }

        if (enhancement.is(ModItems.RELIC_SOCKET_INSCRIPTION.get())) {
            if (applyRelicSocket(taken)) addInscriptionCorruption(taken, RunicConfig.relicSocketInscriptionCorruption());
            return;
        }

        if (enhancement.is(ModItems.DISSONANT_INSCRIPTION.get())) {
            applyDissonant(taken);
            return;
        }

        if (!isEnhancementItem(enhancement)) return;
        RuneSlots.syncUsedToContents(taken);

        if (MythicRuneRegistry.isMythicRune(enhancement)) {
            if (effectiveRemaining(taken) <= 0) return;
            ResourceLocation mythicId = MythicRuneRegistry.getItemRuneId(enhancement);
            if (mythicId == null || RunicItemData.hasMythicRune(taken, mythicId) || !MythicRuneRegistry.canApplyTo(taken, mythicId)) {
                return;
            }
            MythicRuneRegistry.add(taken, mythicId);
            RuneSlots.tryConsumeSlot(taken);
            RunicItemData.addCorruption(taken, corruptionFor(enhancement));
            if (RunicConfig.mythicRuneApplyCurseOnSuccess()
                    && this.level.random.nextDouble() < RunicConfig.mythicRuneExtraCurseChance()) {
                GearAttributes.addLevel(taken, GearAttribute.CURSED, 1);
            }
            taken.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            updateGlintAfter(taken);
            return;
        }

        ResourceLocation synergyId = RuneItem.getItemSynergyId(enhancement);
        if (synergyId != null) {
            if (RunicItemData.hasSynergy(taken, synergyId)) {
                return;
            }
            if (!SynergyRegistry.canApplyTo(taken, synergyId)) {
                return;
            }
            addSynergyInputsForCreativeRune(taken, synergyId);
            RunicItemData.addSynergy(taken, synergyId);
            RunicItemData.addCorruption(taken, RunicConfig.mythicCorruption());
            taken.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            updateGlintAfter(taken);
            return;
        }

        if (effectiveRemaining(taken) <= 0) return;

        RuneStats templateStats = RuneStats.get(enhancement);
        RuneStatType stat = (templateStats != null && !templateStats.isEmpty()) ? getEnhancementStatType(enhancement) : null;

        ItemEnchantments enchants = getEnhancementEnchantments(enhancement);
        boolean hasEnch = enchants != null && !enchants.isEmpty();
        boolean hasStats = stat != null;

        boolean applied = false;

        if (hasStats && canApplyStatTo(taken, stat)) {
            RuneStats base = RuneStats.get(taken);
            RuneStats rolled = RuneStats.rollForApplication(templateStats, this.level.random, isEtching(enhancement));

            boolean changedStats = false;
            if (rolled != null && !rolled.isEmpty()) {
                for (Map.Entry<RuneStatType, Float> e : rolled.view().entrySet()) {
                    if (e.getValue() != 0.0F) {
                        changedStats = true;
                        break;
                    }
                }
            }

            if (changedStats) {
                int shift = instableShift(taken);
                EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);

                for (Map.Entry<RuneStatType, Float> e : rolled.view().entrySet()) {
                    RuneStatType t = e.getKey();
                    float v = e.getValue();
                    if (v == 0.0F) continue;

                    float max = isEtching(enhancement) ? t.etchingMaxPercent() : t.maxPercent();
                    float maxAdj = Math.max(0.0F, max - shift);
                    if (v > maxAdj) v = maxAdj;

                    map.put(t, powerAdjusted(taken, v) * net.revilodev.runic.stat.RuneStacking.multiplier(net.revilodev.runic.stat.RuneStacking.count(taken, t)));
                }

                RuneStats adjusted = map.isEmpty() ? RuneStats.empty() : new RuneStats(map);
                java.util.Map<RuneStatType, Integer> previousStacks = new java.util.EnumMap<>(RuneStatType.class);
                for (RuneStatType type : map.keySet()) previousStacks.put(type, net.revilodev.runic.stat.RuneStacking.count(taken, type));
                RuneStats.set(taken, RuneStats.combine(base, adjusted));
                previousStacks.forEach((type, count) -> net.revilodev.runic.stat.RuneStacking.increment(taken, type, count));
                if (map.containsKey(RuneStatType.LEECHING_CHANCE)) {
                    setLeechingSource(taken, isEtching(enhancement));
                }
                taken.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
                applied = true;
            }
        }

        if (hasEnch) {
            applied = applyEffectEnchant(taken, enchants, isEtching(enhancement)) || applied;
        }

        if (applied) {
            RuneSlots.tryConsumeSlot(taken);
            RunicItemData.addCorruption(taken, corruptionFor(enhancement));
            if (rollSynergies && !isEtching(enhancement)) {
                tryApplyForgedSynergy(taken, enhancementRef(enhancement));
            }
            updateGlintAfter(taken);
        }
    }

    private int corruptionFor(ItemStack enhancement) {
        if (isEtching(enhancement)) return RunicConfig.etchingCorruption();
        if (MythicRuneRegistry.isMythicRune(enhancement)) return RunicConfig.mythicCorruption();
        if (RuneItem.getItemSynergyId(enhancement) != null) return RunicConfig.mythicCorruption();

        ResourceLocation ref = enhancementRef(enhancement);
        EnhancementRarity rarity = EnhancementRarity.COMMON;
        if (ref != null) {
            if (ref.getNamespace().equals(RunicMod.MOD_ID) && ref.getPath().startsWith("stat/")) {
                rarity = EnhancementRarities.getStat(ref.getPath().substring("stat/".length()));
            } else {
                rarity = EnhancementRarities.get(ref);
            }
        }

        return switch (rarity) {
            case COMMON -> RunicConfig.commonCorruption();
            case UNCOMMON -> RunicConfig.uncommonCorruption();
            case RARE -> RunicConfig.rareCorruption();
            case EPIC -> RunicConfig.epicCorruption();
            case LEGENDARY -> RunicConfig.legendaryCorruption();
            case MYTHIC -> RunicConfig.mythicCorruption();
            case SYNERGY -> RunicConfig.mythicCorruption();
            case CURSED -> RunicConfig.rareCorruption();
        };
    }

    private void tryApplyResonanceSynergy(ItemStack taken) {
        List<SynergyRegistry.Definition> possible = SynergyRegistry.possibleSynergies(taken);
        if (possible.isEmpty()) return;

        SynergyRegistry.Definition chosen = possible.get(this.level.random.nextInt(possible.size()));
        if (this.level.random.nextDouble() < RunicItemData.getSynergyChance(taken)) {
            applySynergyResult(taken, chosen);
        } else {
            RunicItemData.addCorruption(taken, RunicConfig.failedSynergyCorruption());
            if (RunicItemData.hasFractured(taken)) {
                RunicItemData.addCorruption(taken, RunicConfig.fracturedExtraFailureCorruption());
            }
        }
    }

    private void tryApplyForgedSynergy(ItemStack taken, ResourceLocation newlyApplied) {
        List<SynergyRegistry.Definition> possible = SynergyRegistry.possibleSynergies(newlyApplied, taken);
        if (possible.isEmpty()) return;

        SynergyRegistry.Definition chosen = possible.get(this.level.random.nextInt(possible.size()));
        if (this.level.random.nextDouble() < RunicItemData.getSynergyChance(taken)) {
            applySynergyResult(taken, chosen);
        }
    }

    private void applySynergyResult(ItemStack stack, SynergyRegistry.Definition chosen) {
        RunicItemData.addSynergy(stack, chosen.result());
        RuneSlots.syncUsedToContents(stack);
        RunicItemData.addCorruption(stack, RunicConfig.successfulSynergyCorruption());
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    private void addSynergyInputsForCreativeRune(ItemStack stack, ResourceLocation synergyId) {
        SynergyRegistry.definitionForResult(synergyId).ifPresent(def -> {
            addStatInput(stack, def.inputA());
            addStatInput(stack, def.inputB());
            RuneSlots.syncUsedToContents(stack);
        });
    }

    // adds stat input
    private void addStatInput(ItemStack stack, ResourceLocation input) {
        if (input == null || !input.getNamespace().equals(RunicMod.MOD_ID) || !input.getPath().startsWith("stat/")) {
            return;
        }
        RuneStatType type = RuneStatType.byId(input.getPath().substring("stat/".length()));
        if (type == null) return;
        RuneStats current = RuneStats.get(stack);
        if (current != null && current.has(type)) return;
        EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
        if (current != null && !current.isEmpty()) {
            map.putAll(current.view());
        }
        map.put(type, powerAdjusted(stack, type.maxPercent()));
        RuneStats.set(stack, new RuneStats(map));
    }

    private ResourceLocation enhancementRef(ItemStack enhancement) {
        ResourceLocation mythicId = MythicRuneRegistry.getItemRuneId(enhancement);
        if (mythicId != null) {
            return mythicId;
        }

        RuneStats stats = RuneStats.get(enhancement);
        if (stats != null && !stats.isEmpty()) {
            RuneStatType stat = getEnhancementStatType(enhancement);
            return stat == null ? null : SynergyRegistry.statId(stat);
        }

        ItemEnchantments enchants = getEnhancementEnchantments(enhancement);
        if (enchants != null && !enchants.isEmpty()) {
            for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchants.entrySet()) {
                if (entry.getIntValue() <= 0) continue;
                Optional<ResourceLocation> id = entry.getKey().unwrapKey().map(ResourceKey::location);
                if (id.isPresent()) return id.get();
            }
        }

        return null;
    }

    private void removeEnhancement(ItemStack stack, ResourceLocation id) {
        if (id == null) return;

        if (id.getNamespace().equals(RunicMod.MOD_ID) && id.getPath().startsWith("stat/")) {
            RuneStatType stat = RuneStatType.byId(id.getPath().substring("stat/".length()));
            if (stat == null) return;
            RuneStats current = RuneStats.get(stack);
            if (current == null || current.isEmpty()) return;
            EnumMap<RuneStatType, Float> map = new EnumMap<>(RuneStatType.class);
            map.putAll(current.view());
            map.remove(stat);
            RuneStats.set(stack, map.isEmpty() ? RuneStats.empty() : new RuneStats(map));
            if (stat == RuneStatType.LEECHING_CHANCE) clearLeechingSource(stack);
            return;
        }

        if (SynergyRegistry.isSynergy(id)) {
            RunicItemData.removeSynergy(stack, id);
            return;
        }

        ItemEnchantments current = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (current.isEmpty()) return;
        ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : current.entrySet()) {
            Optional<ResourceLocation> currentId = entry.getKey().unwrapKey().map(ResourceKey::location);
            if (currentId.isPresent() && currentId.get().equals(id)) continue;
            if (entry.getIntValue() > 0) mut.set(entry.getKey(), entry.getIntValue());
        }
        ItemEnchantments out = mut.toImmutable();
        if (out.isEmpty()) stack.remove(DataComponents.ENCHANTMENTS);
        else stack.set(DataComponents.ENCHANTMENTS, out);
    }

    private boolean applyEffectEnchant(ItemStack target, ItemEnchantments enchants, boolean fromEtching) {
        ItemEnchantments current = target.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(current);

        boolean changed = false;

        for (var entry : enchants.entrySet()) {
            Holder<Enchantment> h = entry.getKey();
            if (!RuneItem.isEffectEnchantment(h)) continue;
            if (EnchantBlacklist.isBlacklisted(h)) continue;

            int desired = cappedDesiredEffectLevel(h, entry.getIntValue(), fromEtching);
            int have = mut.getLevel(h);
            if (have >= desired) continue;

            if (have == 0) {
                List<Holder<Enchantment>> existing = new ArrayList<>(mut.keySet());
                if (!EnchantmentHelper.isEnchantmentCompatible(existing, h)) continue;
            }

            mut.set(h, desired);
            changed = true;
        }

        if (changed) {
            target.set(DataComponents.ENCHANTMENTS, mut.toImmutable());
        }

        return changed;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.access.execute((lvl, pos) -> this.clearContainer(player, input));
        preview.removeItemNoUpdate(0);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, ModBlocks.ARTISANS_WORKBENCH.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;

        int enhIdx = 0;
        int gearIdx = 16;
        int previewIdx = 17;

        int invStart = 18;
        int invEnd = invStart + 36;

        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index == previewIdx) return ItemStack.EMPTY;

        if (index >= invStart) {
            if (isEnhancementItem(stack) || isInscription(stack)) {
                if (!this.moveItemStackTo(stack, isInscription(stack) ? 8 : 0, isInscription(stack) ? 16 : 8, false)) return ItemStack.EMPTY;
            } else {
                if (!this.moveItemStackTo(stack, gearIdx, gearIdx + 1, false)) return ItemStack.EMPTY;
            }
        } else {
            if (!this.moveItemStackTo(stack, invStart, invEnd, false)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();

        return copy;
    }
}
