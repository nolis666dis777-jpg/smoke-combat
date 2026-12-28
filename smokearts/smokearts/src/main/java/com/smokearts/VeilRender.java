package com.smokearts;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** A veiled player is not drawn at all: no body, armour, held items or name tag. */
@EventBusSubscriber(modid = SmokeMod.MODID, value = Dist.CLIENT)
public final class VeilRender {
    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Long until = Veil.UNTIL.get(event.getEntity().getUUID());
        if (until != null && event.getEntity().level().getGameTime() < until) event.setCanceled(true);
    }
}
