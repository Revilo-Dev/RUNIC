package net.revilodev.runic.client;

import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class ArtisansPreviewRenderer {
    private ArtisansPreviewRenderer() {}

    public static void render(GuiGraphicsExtractor gg, ItemStack stack,
                              int absX, int absY, int w, int h, float partialTick) {
        if (stack == null || stack.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;

        gg.enableScissor(absX, absY, absX + w, absY + h);

        gg.pose().pushMatrix();
        gg.pose().translate(absX + w / 2f, absY + (h * 0.55f));

        float s = (Math.min(w, h) * 0.9f) / 16f;
        gg.pose().scale(s, s);

        float t = level != null ? (level.getGameTime() + partialTick)
                : (float) (Util.getMillis() / 50.0);
        float angle = (float) Math.toRadians((t * 2.0f) % 360.0f);
        gg.pose().rotate(angle);
        gg.item(stack, -8, -8);
        gg.pose().popMatrix();

        gg.disableScissor();
    }
}
