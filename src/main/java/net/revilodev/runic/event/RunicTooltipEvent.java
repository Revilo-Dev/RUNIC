package net.revilodev.runic.event;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

import java.util.List;

public final class RunicTooltipEvent extends Event {
    private final ItemStack stack;
    private final List<Component> tooltip;

    public RunicTooltipEvent(ItemStack stack, List<Component> tooltip) {
        this.stack = stack;
        this.tooltip = tooltip;
    }

    public ItemStack stack() { return stack; }
    public List<Component> tooltip() { return tooltip; }
}
