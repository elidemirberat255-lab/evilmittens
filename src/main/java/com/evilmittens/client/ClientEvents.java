package com.evilmittens.client;

import com.evilmittens.EvilMittensMod;
import com.evilmittens.registry.ModEntities;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ClientEvents {
    public static String screenText = "";
    public static int screenTextColor = 0xFFFF0000;
    public static int screenTextTicks = 0;
    public static int clawOverlayTicks = 0;

    private static final ResourceLocation INN_TEX =
            new ResourceLocation(EvilMittensMod.MODID, "textures/entity/evil_mittens_innocent.png");
    private static final ResourceLocation EVIL_TEX =
            new ResourceLocation(EvilMittensMod.MODID, "textures/entity/evil_mittens_evil.png");
    private static final ResourceLocation CLAW_TEX =
            new ResourceLocation(EvilMittensMod.MODID, "textures/gui/claw_scratch.png");

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.EVIL_MITTENS.get(), ctx ->
                new LivingEntityRenderer<>(ctx, new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER)), 0.5F) {
                    @Override
                    public ResourceLocation getTextureLocation(com.evilmittens.entity.EvilMittensEntity entity) {
                        return entity.isEvilForm() ? EVIL_TEX : INN_TEX;
                    }
                });
    }

    public static class ForgeEvents {
        @SubscribeEvent
        public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            GuiGraphics gui = event.getGuiGraphics();
            int w = mc.getWindow().getGuiScaledWidth();
            int h = mc.getWindow().getGuiScaledHeight();

            if (clawOverlayTicks > 0) {
                clawOverlayTicks--;
                RenderSystem.enableBlend();
                gui.blit(CLAW_TEX, 0, 0, 0, 0, w, h, w, h);
                RenderSystem.disableBlend();
            }

            if (screenTextTicks > 0 && !screenText.isEmpty()) {
                screenTextTicks--;
                gui.drawCenteredString(mc.font, screenText, w / 2, h / 3, screenTextColor);
            }
        }
    }
}
