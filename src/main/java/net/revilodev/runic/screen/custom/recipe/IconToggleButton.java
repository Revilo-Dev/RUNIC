package net.revilodev.runic.screen.custom.recipe;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.revilodev.runic.RunicMod;


public final class IconToggleButton extends AbstractWidget {
    private static final Identifier ALL =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "textures/gui/widget/all.png");
    private static final Identifier ALL_H =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "textures/gui/widget/all_highlighted.png");
    private static final Identifier CRAFT =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "textures/gui/widget/craftable.png");
    private static final Identifier CRAFT_H =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "textures/gui/widget/craftable_highlighted.png");

    private final Identifier normal;
    private final Identifier hover;
    private final Runnable onPress;

    private boolean selected;

    private IconToggleButton(int x, int y, Identifier normal, Identifier hover, Runnable onPress) {
        super(x, y, 20, 18, Component.empty());
        this.normal = normal;
        this.hover = hover;
        this.onPress = onPress;
    }

    public static IconToggleButton all(int x, int y, Runnable onPress) {
        return new IconToggleButton(x, y, ALL, ALL_H, onPress);
    }

    public static IconToggleButton craftable(int x, int y, Runnable onPress) {
        return new IconToggleButton(x, y, CRAFT, CRAFT_H, onPress);
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor gg, int mouseX, int mouseY, float partialTick) {
        Identifier tex = (this.isHoveredOrFocused() || this.selected) ? this.hover : this.normal;
        gg.blit(RenderPipelines.GUI_TEXTURED, tex, getX(), getY(), 0, 0, 20, 18, 20, 18);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        this.onPress.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
    }
}
