package net.revilodev.runic.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.api.RunicGear;
import net.revilodev.runic.api.RunicUpgrade;
import net.revilodev.runic.api.RunicUpgradePreview;
import net.revilodev.runic.api.RunicUpgradeService;
import net.revilodev.runic.registry.ModDataComponents;
import net.revilodev.runic.stat.RuneStatType;
import net.revilodev.runic.stat.RuneStats;

import java.util.Optional;

@GameTestHolder(RunicMod.MOD_ID)
public final class RunicGameTests {
    private RunicGameTests() {}

    @GameTest(template = "empty")
    public static void lootCanCreateBaseRunicStats(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
        RunicGear.setBaseStats(stack, RuneStats.single(RuneStatType.ATTACK_DAMAGE, 2.5F));
        helper.assertTrue(RuneStats.get(stack).get(RuneStatType.ATTACK_DAMAGE) == 2.5F,
                "base runic stat was not stored");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void upgradePreviewRejectsCapacityOverflow(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
        stack.set(ModDataComponents.RUNE_SLOTS_CAPACITY.get(), 1);
        RunicUpgrade upgrade = new RunicUpgrade(
                RunicMod.id("stat"),
                Optional.of(RunicMod.id("attack_damage")),
                2.0F,
                1);
        RunicUpgradePreview first = RunicUpgradeService.apply(
                stack, upgrade, helper.getLevel().registryAccess(), RandomSource.create());
        RunicUpgradePreview second = RunicUpgradeService.preview(
                stack, upgrade, helper.getLevel().registryAccess(), RandomSource.create());
        helper.assertTrue(first.allowed(), "first upgrade should fit");
        helper.assertFalse(second.allowed(), "second upgrade should be rejected");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void copiedStacksKeepRunicComponents(GameTestHelper helper) {
        ItemStack original = new ItemStack(Items.DIAMOND_SWORD);
        RunicGear.setBaseStats(original, RuneStats.single(RuneStatType.POWER, 8.0F));
        ItemStack copy = original.copy();
        helper.assertTrue(RuneStats.get(copy).get(RuneStatType.POWER) == 8.0F,
                "runic components were not copied");
        helper.succeed();
    }
}
