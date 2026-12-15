package net.revilodev.runic.screen.custom.recipe;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.revilodev.runic.RunicMod;

public final class RecipeBookButton extends AbstractWidget {
    private static final Identifier NORMAL =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "textures/gui/widget/recipe_button.png");
    private static final Identifier HOVER =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "textures/gui/widget/recipe_button_highlighted.png");

    private final Runnable onPress;
    private boolean selected;

    public RecipeBookButton(int x, int y, Runnable onPress) {
        super(x, y, 20, 18, Component.empty());
        this.onPress = onPress;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor gg, int mouseX, int mouseY, float partialTick) {
        Identifier tex = (this.isHoveredOrFocused() || this.selected) ? HOVER : NORMAL;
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
