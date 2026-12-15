package net.revilodev.runic.screen.custom;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.revilodev.runic.RunicConfig;
import net.revilodev.runic.gear.*;
import net.revilodev.runic.item.ModItems;
import net.revilodev.runic.registry.ModDataComponents;
import net.revilodev.runic.runes.*;
import net.revilodev.runic.stat.*;
import net.revilodev.runic.synergy.SynergyRegistry;
import java.util.*;

public final class ArtisansWorkbenchScreen extends AbstractContainerScreen<ArtisansWorkbenchMenu> {
    private static final Identifier TEX = Identifier.fromNamespaceAndPath("runic", "textures/gui/container/artisans_workbench.png");
    private static final float SCALE = 0.65F;
    private ForgeButton forge;
    private Button cleanse;
    private int scroll;
    private boolean draggingScroll;
    private double scrollGrab;
    private int hoveredRow = -1;
    private long hoverStarted;
    private final List<ItemStack> forgingItems = new ArrayList<>();
    private int observedForgeRevision;
    private long pendingForgeAt, animationStarted;
    private boolean completionSound;
    private void requestForge() {
        if (minecraft == null || minecraft.gameMode == null) return;
        forgingItems.clear();
        for (int i = 0; i < 16; i++) forgingItems.add(menu.getSlot(i).getItem().copy());
        pendingForgeAt = System.currentTimeMillis();
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ArtisansWorkbenchMenu.BUTTON_FORGE);
    }
    private final Map<Integer, Double> expansion = new HashMap<>();
    private int contentHeight;
    private ItemStack expansionItem = ItemStack.EMPTY;
    private double corruption;
    private final double[] scores = new double[3];
    private long lastFrame;
    private record Row(Component text, int color, Component tooltip, boolean heading, String icon) {
        Row(Component text, int color, Component tooltip) { this(text, color, tooltip, false, null); }
    }
    private Row heading(String label) { return new Row(Component.literal(label).withStyle(net.minecraft.ChatFormatting.GOLD, net.minecraft.ChatFormatting.BOLD), 0xffcc55, Component.empty(), true, null); }
    private void icon(GuiGraphicsExtractor gg, String name, int x, int y, int size) {
        gg.blit(RenderPipelines.GUI_TEXTURED, Identifier.fromNamespaceAndPath("runic", "textures/gui/icons/" + name + ".png"), x, y, 0, 0, size, size, size, size);
    }
    public ArtisansWorkbenchScreen(ArtisansWorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 280, 166);
    }
    @Override protected void init() {
        super.init();
        forge = addRenderableWidget(new ForgeButton(leftPos + 78, topPos + 63, this::requestForge));
        cleanse = addRenderableWidget(Button.builder(Component.literal("Cleanse"), button -> {
            var targets = ArtisansWorkbenchMenu.purificationTargets(menu.getGearStack());
            if (targets.isEmpty() || minecraft == null || minecraft.gameMode == null) return;
            var target = targets.get((targets.indexOf(menu.selectedPurificationTarget()) + 1) % targets.size());
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ArtisansWorkbenchMenu.BUTTON_PURIFICATION_BASE + target.ordinal());
        }).bounds(leftPos + 64, topPos + 47, 44, 14).build()); sync();
    }
    private boolean invalid(ItemStack item) {
        var preview = item.get(ModDataComponents.RUNIC_PREVIEW.get());
        return preview != null && preview.contains("failure_key");
    }
    private void sync() {
        long now = System.currentTimeMillis();
        if (menu.forgeRevision() != observedForgeRevision) {
            observedForgeRevision = menu.forgeRevision();
            if (pendingForgeAt != 0) { animationStarted = now; pendingForgeAt = 0; completionSound = false; }
        }
        if (pendingForgeAt != 0 && now - pendingForgeAt > 2000) pendingForgeAt = 0;
        forge.setCanForge(pendingForgeAt == 0 && now - animationStarted > 1000 && !menu.getPreviewStack().isEmpty() && !invalid(menu.getPreviewStack()));
        boolean purification = false;
        for (int i = 8; i < 16; i++) purification |= menu.getSlot(i).getItem().is(ModItems.PURIFICATION_INSCRIPTION.get());
        cleanse.visible = purification && menu.selectedPurificationTarget() != null;
        cleanse.active = ArtisansWorkbenchMenu.purificationTargets(menu.getGearStack()).size() > 1;
        if (menu.selectedPurificationTarget() != null) cleanse.setTooltip(net.minecraft.client.gui.components.Tooltip.create(menu.selectedPurificationTarget().displayName()));
    }
    @Override protected void containerTick() { super.containerTick(); sync(); }
    private ItemStack shown() { return !menu.getPreviewStack().isEmpty() && !invalid(menu.getPreviewStack()) ? menu.getPreviewStack() : menu.getGearStack(); }
    @Override public void extractContents(GuiGraphicsExtractor gg, int mouseX, int mouseY, float partial) {
        gg.blit(RenderPipelines.GUI_TEXTURED, TEX, leftPos, topPos, 0, 0, 280, 166, 280, 166);
        // Repaint the banks at their revised coordinates, including slot bevels.
        for (int bank : new int[] {25, 115}) {
            gg.fill(leftPos + bank - 1, topPos + 7, leftPos + bank + 38, topPos + 82, 0xffc6c6c6);
            for (int n = 0; n < 8; n++) {
                int sx = leftPos + bank + 1 + n % 2 * 18, sy = topPos + 9 + n / 2 * 18;
                gg.fill(sx, sy, sx + 18, sy + 18, 0xff373737);
                gg.fill(sx + 1, sy + 1, sx + 18, sy + 18, 0xffffffff);
                gg.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xff8b8b8b);
            }
        }
        // reuse the plain lower margin instead of a score backdrop
        gg.blit(RenderPipelines.GUI_TEXTURED, TEX, leftPos + 185, topPos + 114, 185, 132, 86, 15, 280, 166);
        for (int i = 8; i < 16; i++) if (!menu.getSlot(i).hasItem())
            icon(gg, "inscription-icon", leftPos + 117 + i % 2 * 18, topPos + 10 + (i - 8) / 2 * 18, 16);
        // The gear slot has no equipment placeholder, and is shifted by one pixel.
        gg.fill(leftPos + 77, topPos + 25, leftPos + 97, topPos + 45, 0xffc6c6c6);
        int gearX = leftPos + 78, gearY = topPos + 26;
        gg.fill(gearX, gearY, gearX + 18, gearY + 18, 0xff373737);
        gg.fill(gearX + 1, gearY + 1, gearX + 18, gearY + 18, 0xffffffff);
        gg.fill(gearX + 1, gearY + 1, gearX + 17, gearY + 17, 0xff8b8b8b);
        for (int i = 0; i < 8; i++) if (!menu.getSlot(i).hasItem())
            icon(gg, "rune-icon", leftPos + 27 + i % 2 * 18, topPos + 10 + i / 2 * 18, 16);
        // Keep the black stats field strictly within x=185..271, above the scores.
        gg.fill(leftPos + 271, topPos + 7, leftPos + 277, topPos + 129, 0xffc6c6c6);
        // Score area uses the unadorned texture; no score backdrop is drawn.
    }
    
    private void small(GuiGraphicsExtractor gg, Component text, int x, int y, int color, boolean shadow) {
        gg.pose().pushMatrix(); gg.pose().translate(x, y); gg.pose().scale(SCALE, SCALE);
        gg.text(font, text, 0, 0, color, shadow); gg.pose().popMatrix();
    }
    private List<Row> rows(ItemStack item) {
        List<Row> rows = new ArrayList<>(); ItemStack base = menu.getGearStack();
        rows.add(heading("Base stats"));
        var prototype = new ItemStack(item.getItem());
        for (var attribute : net.revilodev.runic.item.FundamentalStats.attributes(item)) {
            double original = net.revilodev.runic.item.FundamentalStats.value(prototype, attribute, minecraft.player);
            double effective = net.revilodev.runic.item.FundamentalStats.value(item, attribute, minecraft.player);
            boolean changed = Math.abs(original - effective) > 0.0001;
            Component detail = Component.literal(String.format(Locale.ROOT, "Base %.2f", original));
            if (changed) detail = detail.copy().append(String.format(Locale.ROOT, " %+.1f%% = %.2f", original == 0 ? 0 : (effective / original - 1) * 100, effective));
            rows.add(new Row(Component.translatable(attribute.value().getDescriptionId()).append(String.format(Locale.ROOT, ": %.2f", effective)), changed ? 0xffdd55 : 0xdddddd, detail));
        }
        if (item.isDamageableItem()) rows.add(new Row(Component.literal("Durability: " + (item.getMaxDamage() - item.getDamageValue()) + "/" + item.getMaxDamage()), item.getMaxDamage() != prototype.getMaxDamage() ? 0xffdd55 : 0xdddddd, Component.literal("Base maximum " + prototype.getMaxDamage() + "; effective maximum " + item.getMaxDamage())));
        rows.add(heading("Stat enchants"));
        var possible = SynergyRegistry.possibleSynergies(item);
        for (var entry : RuneStats.get(item).view().entrySet()) {
            var type = entry.getKey(); float value = entry.getValue();
            boolean added = Math.abs(value - RuneStats.get(base).get(type)) > 0.001F;
            boolean star = possible.stream().anyMatch(d -> d.inputA().equals(SynergyRegistry.statId(type)) || d.inputB().equals(SynergyRegistry.statId(type)));
            Component text = Component.translatable("tooltip.runic.stat." + type.id()).append(Component.literal(String.format(Locale.ROOT, " %+.1f%s", value, type.isPercentBased() ? "%" : "")).withStyle(added ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.AQUA));
            if (star) text = Component.literal("★ ").withStyle(net.minecraft.ChatFormatting.YELLOW).append(text.copy().withStyle(added ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.WHITE));
            rows.add(new Row(text, added ? 0x66ff77 : 0xeeeeee, Component.translatable("tooltip.runic.stat_desc." + type.id()).append(Component.literal(String.format(Locale.ROOT, " Stacks: %d. Next rune contributes %.1f%% of its roll (100%%, 50%%, 33.3%%, ...); each uses a slot. Stat caps still apply.", RuneStacking.count(item, type), RuneStacking.multiplier(RuneStacking.count(item, type)) * 100))).append(star ? String.format(Locale.ROOT, " Possible synergy: %.0f%%", RunicItemData.getSynergyChance(item) * 100) : "")));
        }
        rows.add(heading("Enhancements"));
        var baseEnchants = base.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        item.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet().forEach(e -> {
            var rarity = net.revilodev.runic.loot.rarity.EnhancementRarities.get(e.getKey());
            Component name = rarity.applyTo(net.minecraft.world.item.enchantment.Enchantment.getFullname(e.getKey(), e.getIntValue()));
            boolean added = e.getIntValue() > baseEnchants.getLevel(e.getKey());
            if (added) name = name.copy().withStyle(net.minecraft.ChatFormatting.GREEN);
            String key = "tooltip.runic." + e.getKey().unwrapKey().orElseThrow().identifier().getPath();
            Component desc = net.minecraft.locale.Language.getInstance().has(key) ? Component.translatable(key) : Component.literal("Applies " + e.getKey().value().description().getString() + " at level " + e.getIntValue() + ".");
            rows.add(new Row(name, added ? 0x66ff77 : 0xeeeeee, desc));
        });
        for (var id : RunicItemData.getSynergies(item)) {
            String key = id.getPath().replace("synergy/", "");
            Component name = Component.literal(net.revilodev.runic.item.GearTooltips.synergyIcon(id) + " ").withStyle(net.minecraft.ChatFormatting.GOLD)
                    .append(net.revilodev.runic.item.RarityTintedItemName.tintedName(net.minecraft.ChatFormatting.GOLD, item, Component.translatable("tooltip.runic.synergy." + key)));
            rows.add(new Row(name, 0xffd45a, Component.translatable("tooltip.runic.synergy_desc." + key)));
        }
        for (var id : RunicItemData.getMythicRunes(item)) rows.add(new Row(net.revilodev.runic.item.RarityTintedItemName.tintedName(net.minecraft.ChatFormatting.DARK_PURPLE, item, Component.translatable("tooltip.runic.mythic." + id.getPath().replace("mythic/", ""))), 0xff66ee, Component.translatable("tooltip.runic.mythic_desc." + id.getPath().replace("mythic/", ""))));
        var relic = RunicItemData.getRelicId(item);
        if (relic != null) {
            rows.add(heading("Artifact"));
            String path = relic.getPath();
            String picture = path.contains("dragon") ? "relic-dragon-icon" : path.contains("guardian") ? "relic-elder-icon" : path.contains("warden") ? "relic-warden-icon" : "relic-wither-icon";
            rows.add(new Row(net.revilodev.runic.relic.RelicRegistry.displayName(relic), 0xffcc66, Component.translatable("tooltip.runic.relic_base." + path), false, picture));
        }
        boolean anyAttributes = Arrays.stream(GearAttribute.values()).anyMatch(attr -> GearAttributes.has(item, attr));
        if (anyAttributes) rows.add(heading("Attributes"));
        for (var attr : GearAttribute.values()) if (GearAttributes.has(item, attr)) rows.add(new Row(attr.displayName().copy().append(" " + GearAttributes.getLevel(item, attr)), 0xeeeeee, Component.translatable("tooltip.runic.attribute_desc." + attr.id())));
        return rows;
    }
    @Override public void extractRenderState(GuiGraphicsExtractor gg, int mouseX, int mouseY, float partial) {
        super.extractRenderState(gg, mouseX, mouseY, partial); ItemStack item = shown(); int x = leftPos + 185, y = topPos + 10;
        if (!ItemStack.isSameItemSameComponents(item, expansionItem)) {
            expansion.clear(); scroll = 0; expansionItem = item.copy();
        }
        if (!item.isEmpty()) {
            int cap = RuneSlots.capacity(item), used = RuneSlots.used(item), oldUsed = RuneSlots.used(menu.getGearStack()), oldCap = RuneSlots.capacity(menu.getGearStack());
            boolean synergy = !RunicItemData.getSynergies(item).isEmpty();
            int count = Math.min(cap, 20), width = font.width(String.valueOf(net.revilodev.runic.item.GearTooltips.SLOT_EMPTY));
            int slotsX = x + (86 - Math.round((count + (synergy ? 1 : 0)) * width * SCALE)) / 2;
            for (int i = 0; i < count; i++) {
                int color = menu.slotsOverflow() ? 0xff5555 : i >= oldCap || i >= used && i < oldUsed ? 0x55ff77 : i >= oldUsed && i < used ? 0x888888 : 0xffffff;
                small(gg, Component.literal(String.valueOf(i < used ? net.revilodev.runic.item.GearTooltips.SLOT_FILLED : net.revilodev.runic.item.GearTooltips.SLOT_EMPTY)), slotsX + Math.round(i * width * SCALE), y, color, false);
            }
            if (synergy) small(gg, Component.literal(String.valueOf(net.revilodev.runic.item.GearTooltips.SLOT_FILLED)), slotsX + Math.round(count * width * SCALE), y, 0xffcc33, false);
            long now = System.nanoTime(); double blend = lastFrame == 0 ? 1 : 1 - Math.exp(-Math.min(0.1, (now - lastFrame) / 1e9) * 9); lastFrame = now;
            double target = 100.0 * RunicItemData.getCorruption(item) / Math.max(1, RunicConfig.exhaustedCorruptionThreshold()); corruption += (target - corruption) * blend;
            gg.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("hud/experience_bar_background"), x + 2, y + 12, 82, 5);
            gg.enableScissor(x + 2, y + 12, x + 2 + (int) (82 * Math.clamp(corruption / 100, 0, 1)), y + 17);
            gg.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("hud/experience_bar_progress"), x + 2, y + 12, 82, 5); gg.disableScissor();
            Component corruptionText = Component.literal(String.format(Locale.ROOT, "Corruption %.0f%%", corruption));
            small(gg, corruptionText, x + (86 - Math.round(font.width(corruptionText) * SCALE)) / 2, y + 19, 0xdd99ff, false);
            if (menu.usesCapacity()) small(gg, Component.literal("Capacity " + menu.capacityUsed() + "/" + menu.capacityMaximum() + "%"), x, y + 27, 0x99ddff, false);
            var rows = rows(item); int start = menu.usesCapacity() ? 43 : 35;
            int viewport = 114 - start;
            double rowY = topPos + start - scroll;
            gg.enableScissor(x, topPos + start - 1, leftPos + 271, topPos + 114);
            int totalHeight = 0;
            int hitRow = -1;
            int stripe = 0;
            for (int i = 0; i < rows.size(); i++) {
                Row row = rows.get(i);
                if (row.heading()) stripe = 0;
                int rowAlpha = stripe % 2 == 0 ? 13 : 26;
                if (!row.heading()) stripe++;
                var description = font.split(row.tooltip(), 118);
                double old = expansion.getOrDefault(i, 0.0);
                boolean over = !row.heading() && mouseX >= x && mouseX < leftPos + 267 && !draggingScroll && mouseY >= Math.max(topPos + start, rowY) && mouseY < Math.min(topPos + 114, rowY + 9 + old);
                if (over) hitRow = i;
                double targetHeight = over && hoveredRow == i && System.currentTimeMillis() - hoverStarted >= 1000 ? description.size() * 7 + 3 : 0;
                double expanded = old + (targetHeight - old) * blend;
                if (Math.abs(expanded - targetHeight) < 0.2) expanded = targetHeight;
                expansion.put(i, expanded);
                int ry = (int) rowY, height = 9 + (int) Math.ceil(expanded);
                if (ry + height >= topPos + start && ry < topPos + 114) {
                    int drawY = ry;
                    if (!row.heading()) {
                        int alpha = rowAlpha;

                        gg.fill(x, drawY, leftPos + 267, drawY + height, alpha << 24 | 0xffffff);
                    }
                    int textX = x + 2;
                    if (row.icon() != null) { icon(gg, row.icon(), textX, drawY, 7); textX += 9; }
                    gg.pose().pushMatrix(); gg.pose().translate(textX, drawY + 1); gg.pose().scale(SCALE, SCALE);
                    var nameLines = font.split(row.text(), (int) ((leftPos + 265 - textX) / SCALE));
                    if (!nameLines.isEmpty()) gg.text(font, nameLines.getFirst(), 0, 0, row.color(), over);
                    gg.pose().popMatrix();
                    if (expanded > 0 && drawY + 9 < topPos + 114) {
                        gg.enableScissor(x, Math.max(topPos + start - 1, drawY + 9), leftPos + 271, Math.min(topPos + 114, drawY + height));
                        for (int n = 0; n < description.size(); n++) {
                            gg.pose().pushMatrix(); gg.pose().translate(x + 3, drawY + 10 + n * 7); gg.pose().scale(SCALE, SCALE);
                            gg.text(font, description.get(n), 0, 0, 0xaaaaaa, false); gg.pose().popMatrix();
                        }
                        gg.disableScissor();
                    }
                }
                rowY += height; totalHeight += height;
            }
            gg.disableScissor(); contentHeight = totalHeight;
            if (hitRow != hoveredRow) { hoveredRow = hitRow; hoverStarted = System.currentTimeMillis(); }
            scroll = Math.clamp(scroll, 0, Math.max(0, totalHeight - viewport));
            drawScrollbar(gg);
            double[] targets = {Math.clamp(attributeValue(item, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 1) * 5, 0, 100), Math.clamp(RuneStats.get(item).get(RuneStatType.POWER) + RuneStats.get(item).get(RuneStatType.ABILITY_POWER), 0, 100), Math.clamp(attributeValue(item, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED, 4) * 25, 0, 100)};
            String[] icons = {Component.translatable("tooltip.runic.stat.attack_damage").getString().split(" ")[0], Component.translatable("tooltip.runic.stat.power").getString().split(" ")[0], Component.translatable("tooltip.runic.stat.attack_speed").getString().split(" ")[0]}; String[] labels = {"Damage", "Power", "Speed"};
            int[] scoreColors = {0xff5555, 0xbb77ff, 0x5599ff};
            for (int i = 0; i < 3; i++) {
                scores[i] += (targets[i] - scores[i]) * blend;
                int cx = x + i * 29 + 14;
                centered(gg, Component.literal(icons[i]), cx, topPos + 120, 1.4F, scoreColors[i]);
                centered(gg, Component.literal(labels[i]), cx, topPos + 137, 0.8F, scoreColors[i]);
                centered(gg, Component.literal(String.format(Locale.ROOT, "%.1f", scores[i])), cx, topPos + 149, 0.9F, scoreColors[i]);
            }

        }
        if (!menu.getPreviewStack().isEmpty() && invalid(menu.getPreviewStack())) {
            var tag = menu.getPreviewStack().get(ModDataComponents.RUNIC_PREVIEW.get());
            Component reason = Component.translatable(tag == null ? "message.runic.invalid" : tag.getStringOr("failure_key", "message.runic.invalid"));
            small(gg, Component.literal("Cannot forge (hover)"), x, topPos + 153, 0xff7777, false);
            if (mouseX >= x && mouseX < leftPos + 271 && mouseY >= topPos + 151 && mouseY < topPos + 165)
                gg.setTooltipForNextFrame(font, reason, mouseX, mouseY);
        }
        renderForgeAnimation(gg);
    }
    private void centered(GuiGraphicsExtractor gg, Component text, int center, int y, float scale, int color) {
        gg.pose().pushMatrix(); gg.pose().translate(center, y); gg.pose().scale(scale, scale);
        gg.text(font, text, -font.width(text) / 2, 0, color, true); gg.pose().popMatrix();
    }
    private void renderForgeAnimation(GuiGraphicsExtractor gg) {
        if (animationStarted == 0) return;
        double elapsed = (System.currentTimeMillis() - animationStarted) / 1000.0;
        if (elapsed > 1.1) return;
        gg.pose().pushMatrix();
        if (elapsed < 0.65) {
            double t = Math.clamp(elapsed / 0.65, 0, 1), eased = t * t * (3 - 2 * t);
            for (int i = 0; i < forgingItems.size(); i++) if (!forgingItems.get(i).isEmpty()) {
                int sx = (i < 8 ? 27 : 117) + i % 2 * 18, sy = 10 + (i % 8) / 2 * 18;
                int px = leftPos + (int) Math.round(sx + (79 - sx) * eased);
                int py = topPos + (int) Math.round(sy + (27 - sy) * eased - Math.sin(t * Math.PI) * 10);
                float size = (float) (1 - t * 0.65);
                gg.pose().pushMatrix(); gg.pose().translate(px + 8, py + 8); gg.pose().scale(size, size);
                gg.item(forgingItems.get(i), -8, -8); gg.pose().popMatrix();
            }
        } else {
            if (!completionSound && minecraft != null && minecraft.player != null) {
                minecraft.player.playSound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.4F); completionSound = true;
            }
            double t = (elapsed - 0.65) / 0.45;
            for (int i = 0; i < 18; i++) {
                double angle = i * Math.PI * 2 / 18, radius = 4 + 24 * t;
                int px = leftPos + 87 + (int) (Math.cos(angle) * radius), py = topPos + 35 + (int) (Math.sin(angle) * radius);
                int alpha = (int) (255 * Math.max(0, 1 - t));
                gg.fill(px - 1, py - 1, px + 1, py + 1, alpha << 24 | (i % 2 == 0 ? 0xffdd77 : 0xdbaaff));
            }
        }
        gg.pose().popMatrix();
    }
    private int viewportTop() { return topPos + (menu.usesCapacity() ? 43 : 35); }
    private int viewportHeight() { return topPos + 114 - viewportTop(); }
    private int maximumScroll() { return Math.max(0, contentHeight - viewportHeight()); }
    private int thumbHeight() { return Math.min(viewportHeight(), Math.max(12, viewportHeight() * viewportHeight() / Math.max(1, contentHeight))); }
    private int thumbTop() { return viewportTop() + (maximumScroll() == 0 ? 0 : scroll * (viewportHeight() - thumbHeight()) / maximumScroll()); }
    private void drawScrollbar(GuiGraphicsExtractor gg) {
        if (maximumScroll() == 0) return;
        gg.fill(leftPos + 268, viewportTop(), leftPos + 271, topPos + 114, 0x66333333);
        gg.fill(leftPos + 268, thumbTop(), leftPos + 271, thumbTop() + thumbHeight(), draggingScroll ? 0xffdddddd : 0xff999999);
    }
    private void dragScrollbar(double y) {
        int travel = viewportHeight() - thumbHeight();
        scroll = travel <= 0 ? 0 : (int) Math.round(Math.clamp((y - viewportTop() - scrollGrab) / travel, 0, 1) * maximumScroll());
        hoveredRow = -1; hoverStarted = System.currentTimeMillis();
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        if (event.button() == 0 && x >= leftPos + 267 && x < leftPos + 272 && y >= viewportTop() && y < topPos + 114 && maximumScroll() > 0) {
            scrollGrab = y >= thumbTop() && y < thumbTop() + thumbHeight() ? y - thumbTop() : thumbHeight() / 2.0;
            draggingScroll = true; dragScrollbar(y); return true;
        }
        return super.mouseClicked(event, doubleClick);
    }
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dx, double dy) {
        if (draggingScroll && event.button() == 0) { dragScrollbar(event.y()); return true; }
        return super.mouseDragged(event, dx, dy);
    }
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        if (event.button() == 0 && draggingScroll) { draggingScroll = false; return true; }
        return super.mouseReleased(event);
    }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (x >= leftPos + 185 && x < leftPos + 271 && y >= topPos + 35 && y < topPos + 114) { scroll = Math.clamp(scroll - (int) Math.round(vertical * 12), 0, maximumScroll()); hoveredRow = -1; hoverStarted = System.currentTimeMillis(); return true; }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }
    private static double attributeValue(ItemStack item, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double base) {
        return net.revilodev.runic.item.FundamentalStats.value(item, attribute, net.minecraft.client.Minecraft.getInstance().player);
    }
}
