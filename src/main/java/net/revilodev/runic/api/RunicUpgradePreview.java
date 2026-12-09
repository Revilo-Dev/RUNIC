package net.revilodev.runic.api;

import net.minecraft.world.item.ItemStack;

public record RunicUpgradePreview(boolean allowed, RunicUpgradeService.Reason reason,
                                   ItemStack result, int slotCost, int remainingSlots,
                                   int capacityUsed, int capacityMaximum) {
    public static RunicUpgradePreview rejected(RunicUpgradeService.Reason reason, ItemStack source) {
        return new RunicUpgradePreview(false, reason, source.copy(), 0, 0, 0, 0);
    }
}
