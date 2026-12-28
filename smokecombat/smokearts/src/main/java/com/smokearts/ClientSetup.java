package com.smokearts;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

import java.util.UUID;

@EventBusSubscriber(modid = SmokeMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SmokeMod.SOLDIER.get(), CloneRenderer::new);
        event.registerEntityRenderer(SmokeMod.NIMBUS.get(), NimbusRenderer::new);
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(SmokeMod.WISP.get(), sprites ->
                (type, level, x, y, z, xs, ys, zs) -> new WispParticle(level, x, y, z, xs, ys, zs, sprites));
    }

    private static final class CloneRenderer
            extends HumanoidMobRenderer<SmokeSoldier, PlayerModel<SmokeSoldier>> {
        private final PlayerModel<SmokeSoldier> wide;
        private final PlayerModel<SmokeSoldier> slim;

        CloneRenderer(EntityRendererProvider.Context context) {
            super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
            wide = model;
            slim = new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
            addLayer(new HumanoidArmorLayer<>(this,
                    new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidArmorModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                    context.getModelManager()));
        }

        private static PlayerSkin skin(SmokeSoldier clone) {
            UUID id = clone.ownerId();
            if (id == null) return DefaultPlayerSkin.get(clone.getUUID());
            var connection = Minecraft.getInstance().getConnection();
            var info = connection == null ? null : connection.getPlayerInfo(id);
            return info == null ? DefaultPlayerSkin.get(id) : info.getSkin();
        }

        @Override
        public void render(SmokeSoldier clone, float yaw, float partial, PoseStack pose,
                           MultiBufferSource buffers, int light) {
            model = skin(clone).model() == PlayerSkin.Model.SLIM ? slim : wide;
            model.crouching = clone.isCrouching();
            super.render(clone, yaw, partial, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(SmokeSoldier clone) {
            return skin(clone).texture();
        }
    }
}
