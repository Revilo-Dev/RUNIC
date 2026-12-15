package net.revilodev.runic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.revilodev.runic.RunicMod;
import net.revilodev.runic.effect.ModMobEffects;
import net.revilodev.runic.synergy.SynergyEffects;

@EventBusSubscriber(modid = RunicMod.MOD_ID, value = Dist.CLIENT)
public final class FrozenClientEffects {
    private static final Identifier SNOW_OUTLINE =
            Identifier.withDefaultNamespace("textures/misc/powder_snow_outline.png");

    private FrozenClientEffects() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        MobEffectInstance effect = mc.player.getEffect(ModMobEffects.FROZEN);
        if (effect != null) {
            mc.player.setTicksFrozen(mc.player.getTicksRequiredToFreeze());
        } else if (mc.player.getTicksFrozen() > 0) {
            mc.player.setTicksFrozen(0);
        }
    }

    @SubscribeEvent
    public static void onFrozenOverlay(RenderGuiEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || SynergyEffects.frozenPhase(mc.player) <= 0) return;

        GuiGraphicsExtractor gg = event.getGuiGraphics();
        int w = gg.guiWidth();
        int h = gg.guiHeight();

        gg.blit(RenderPipelines.GUI_TEXTURED, SNOW_OUTLINE, 0, 0, 0.0F, 0.0F, w, h, w, h, 0x73FFFFFF);
        gg.fill(0, 0, w, h, 0x30A6D8FF);
    }

    @SubscribeEvent
    public static void onLivingPre(RenderLivingEvent.Pre<?, ?, ?> event) {
        var state = event.getRenderState();
        if (!state.isFullyFrozen) return;

        float strength = 0.025F;
        double time = state.ageInTicks * 0.9D;
        double x = Math.sin(time * 2.7D) * strength;
        double z = Math.cos(time * 2.1D) * strength;
        event.getPoseStack().translate(x, 0.0D, z);
    }

    @SubscribeEvent
    public static void onLivingPost(RenderLivingEvent.Post<?, ?, ?> event) {
        var state = event.getRenderState();
        if (!state.isFullyFrozen) return;

        drawIceCube(state.boundingBoxWidth, state.boundingBoxHeight,
                event.getPoseStack(), event.getSubmitNodeCollector());
    }

    private static void drawIceCube(float entityWidth, float entityHeight,
                                    com.mojang.blaze3d.vertex.PoseStack poseStack,
                                    SubmitNodeCollector collector) {
        float width = Math.max(0.2F, entityWidth + 0.18F);
        float height = Math.max(0.2F, entityHeight + 0.18F);

        poseStack.pushPose();
        poseStack.translate(-width * 0.5F, 0.0F, -width * 0.5F);
        poseStack.scale(width, height, width);
        BlockModelRenderState renderState = new BlockModelRenderState();
        Minecraft.getInstance().getBlockModelResolver().update(
                renderState, Blocks.ICE.defaultBlockState(), BlockDisplayContext.create());
        renderState.submit(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, 0, 0);
        poseStack.popPose();
    }
}
