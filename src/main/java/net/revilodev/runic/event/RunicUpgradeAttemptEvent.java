package net.revilodev.runic.event;

import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import net.revilodev.runic.api.RunicUpgrade;

public final class RunicUpgradeAttemptEvent extends Event implements ICancellableEvent {
    private final ItemStack stack;
    private final RunicUpgrade upgrade;

    public RunicUpgradeAttemptEvent(ItemStack stack, RunicUpgrade upgrade) {
        this.stack = stack;
        this.upgrade = upgrade;
    }

    public ItemStack stack() { return stack; }
    public RunicUpgrade upgrade() { return upgrade; }
}
