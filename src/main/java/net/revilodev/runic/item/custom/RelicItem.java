package net.revilodev.runic.item.custom;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.revilodev.runic.relic.RelicRegistry;

import java.util.List;
import java.util.ArrayList;


public final class RelicItem extends Item {
    private final Identifier relicId;

    public RelicItem(Properties properties, Identifier relicId) {
        super(properties);
        this.relicId = relicId;
    }

    public Identifier relicId() {
        return relicId;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display,
                                java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.runic.use_artisans_workbench").withStyle(ChatFormatting.DARK_GRAY));
        List<Component> lines = new ArrayList<>();
        RelicRegistry.appendRelicItemTooltip(relicId, lines, net.minecraft.client.Minecraft.getInstance().hasControlDown());
        lines.forEach(tooltip);
    }
}
