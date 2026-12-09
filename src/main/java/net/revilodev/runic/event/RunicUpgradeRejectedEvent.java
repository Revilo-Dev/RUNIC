package net.revilodev.runic.event;

import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.revilodev.runic.api.RunicUpgrade;
import net.revilodev.runic.api.RunicUpgradeService;

public final class RunicUpgradeRejectedEvent extends Event {
    private final ItemStack stack;
    private final RunicUpgrade upgrade;
    private final RunicUpgradeService.Reason reason;

    public RunicUpgradeRejectedEvent(ItemStack stack, RunicUpgrade upgrade, RunicUpgradeService.Reason reason) {
        this.stack = stack;
        this.upgrade = upgrade;
        this.reason = reason;
    }

    public ItemStack stack() { return stack; }
    public RunicUpgrade upgrade() { return upgrade; }
    public RunicUpgradeService.Reason reason() { return reason; }
}
