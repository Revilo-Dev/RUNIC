package net.revilodev.runic.item;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

// share effective item values between the tooltip and workbench
public final class FundamentalStats {
    private FundamentalStats() {}
    public static double value(ItemStack item, Holder<Attribute> attribute, Player player) {
        double base = player != null && player.getAttribute(attribute) != null
                ? player.getAttributeBaseValue(attribute) : attribute.value().getDefaultValue();
        double add = 0, multipliedBase = 0, multipliedTotal = 1;
        EquipmentSlot slot = net.revilodev.runic.runes.RunicItemTargets.armorSlot(item);
        if (slot == null) slot = EquipmentSlot.MAINHAND;
        for (var entry : item.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
            if (!entry.attribute().equals(attribute) || !entry.slot().test(slot)) continue;
            switch (entry.modifier().operation()) {
                case ADD_VALUE -> add += entry.modifier().amount();
                case ADD_MULTIPLIED_BASE -> multipliedBase += entry.modifier().amount();
                case ADD_MULTIPLIED_TOTAL -> multipliedTotal *= 1 + entry.modifier().amount();
            }
        }
        return attribute.value().sanitizeValue(combine(base, add, multipliedBase, multipliedTotal));
    }
    public static double combine(double base, double add, double multipliedBase, double multipliedTotal) {
        return (base + add) * (1 + multipliedBase) * multipliedTotal;
    }
    public static java.util.List<Holder<Attribute>> attributes(ItemStack item) {
        java.util.Set<Holder<Attribute>> attributes = new java.util.LinkedHashSet<>();
        for (var entry : item.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) attributes.add(entry.attribute());
        if (net.revilodev.runic.runes.RunicItemTargets.isWeapon(item)) {
            attributes.add(Attributes.ATTACK_DAMAGE); attributes.add(Attributes.ATTACK_SPEED); attributes.add(Attributes.ENTITY_INTERACTION_RANGE);
        }
        return java.util.List.copyOf(attributes);
    }
}
