
package net.revilodev.runic.screen.custom;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.revilodev.runic.RunicMod;


public final class ForgeButton extends AbstractButton {
    private static final Identifier TEX =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "textures/gui/widget/forge_button.png");
    private static final Identifier TEX_H =
            Identifier.fromNamespaceAndPath(RunicMod.MOD_ID, "textures/gui/widget/forge_button_highlighted.png");

    private final Runnable onPress;
    private boolean canForge;
    private long rejectedAt;
    private static final Identifier TEX_DISABLED = Identifier.fromNamespaceAndPath(
            RunicMod.MOD_ID, "textures/gui/widget/forge_button_disabled.png");
    public void setCanForge(boolean value) { canForge = value; }
    private static final Identifier TEX_UNAVAILABLE = Identifier.fromNamespaceAndPath(
            RunicMod.MOD_ID, "textures/gui/widget/forge_button_unavailable.png");

    public ForgeButton(int x, int y, Runnable onPress) {
        super(x, y, 19, 18, Component.empty());
        this.onPress = onPress;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        if (!canForge) { rejectedAt = System.currentTimeMillis(); return; }
        if (this.active && onPress != null) onPress.run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor gg, int mouseX, int mouseY, float partialTick) {
        boolean hovered = this.isMouseOver(mouseX, mouseY);
        long elapsed = System.currentTimeMillis() - rejectedAt;
        boolean rejected = elapsed < 400;
        int shake = rejected ? (int) Math.round(Math.sin(elapsed * 0.09) * 3 * (1 - elapsed / 400.0)) : 0;
        gg.blit(RenderPipelines.GUI_TEXTURED, rejected ? TEX_UNAVAILABLE : !canForge ? TEX_DISABLED : hovered ? TEX_H : TEX,
                getX() + shake, getY(), 0, 0, this.width, this.height, this.width, this.height);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
    }
}
