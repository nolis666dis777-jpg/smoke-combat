package com.smokearts;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = SmokeMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SmokeMod.SOLDIER.get(), SoldierRenderer::new);
    }

    private static final class SoldierRenderer
            extends HumanoidMobRenderer<SmokeSoldier, HumanoidModel<SmokeSoldier>> {
        private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
                SmokeMod.MODID, "textures/entity/smoke_soldier.png");

        SoldierRenderer(EntityRendererProvider.Context context) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.3F);
        }

        @Override
        public ResourceLocation getTextureLocation(SmokeSoldier entity) {
            return TEXTURE;
        }

        @Override
        protected RenderType getRenderType(SmokeSoldier entity, boolean visible, boolean translucent, boolean glowing) {
            return RenderType.entityTranslucent(TEXTURE);
        }
    }
}
