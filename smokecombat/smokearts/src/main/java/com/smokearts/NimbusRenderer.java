package com.smokearts;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** Draws the nimbus as a cluster of squashed smoke puffs. */
class NimbusRenderer extends EntityRenderer<SmokeNimbus> {
    // x, y, z, width, height
    private static final float[][] PUFFS = {
            {0, 0, 0, 1.2F, 0.45F}, {0.55F, 0.05F, 0.25F, 0.7F, 0.35F}, {-0.55F, 0.05F, 0.2F, 0.7F, 0.35F},
            {0.3F, 0, -0.55F, 0.8F, 0.35F}, {-0.35F, 0, -0.5F, 0.6F, 0.3F}, {0, 0.05F, 0.6F, 0.65F, 0.3F},
            {0, 0.02F, -0.95F, 0.4F, 0.2F}};

    NimbusRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SmokeNimbus nimbus, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-yaw));
        for (float[] puff : PUFFS) {
            pose.pushPose();
            pose.translate(puff[0] - puff[3] / 2, puff[1], puff[2] - puff[3] / 2);
            pose.scale(puff[3], puff[4], puff[3]);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                    SmokeMod.SOLID_SMOKE.get().defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
        super.render(nimbus, yaw, partial, pose, buffers, light);
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(SmokeNimbus nimbus) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
