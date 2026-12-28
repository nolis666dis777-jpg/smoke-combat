package com.smokearts;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class ClientControls {
    private static final String CATEGORY = "key.categories.smokearts";
    private static final KeyMapping GRAB = new KeyMapping("key.smokearts.grab", GLFW.GLFW_KEY_R, CATEGORY);
    private static final KeyMapping PUSH = new KeyMapping("key.smokearts.push", GLFW.GLFW_KEY_C, CATEGORY);
    private static final KeyMapping SLAM = new KeyMapping("key.smokearts.slam", GLFW.GLFW_KEY_X, CATEGORY);
    private static final KeyMapping FLY = new KeyMapping("key.smokearts.fly", GLFW.GLFW_KEY_G, CATEGORY);
    private static final KeyMapping USE = new KeyMapping("key.smokearts.use", GLFW.GLFW_KEY_V, CATEGORY);
    private static final KeyMapping NEXT = new KeyMapping("key.smokearts.next", GLFW.GLFW_KEY_B, CATEGORY);
    private static boolean grab, push, slam;

    private static void send(int code, int value) {
        PacketDistributor.sendToServer(new Payloads.Action(code, value));
    }

    /** Sends one message when a held key goes down and one when it comes up. */
    private static boolean edge(KeyMapping key, boolean was, int down, int up) {
        boolean now = key.isDown();
        if (now != was) send(now ? down : up, 0);
        return now;
    }

    @EventBusSubscriber(modid = SmokeMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(GRAB);
            event.register(PUSH);
            event.register(SLAM);
            event.register(FLY);
            event.register(USE);
            event.register(NEXT);
        }

        @SubscribeEvent
        public static void hud(RegisterGuiLayersEvent event) {
            event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(SmokeMod.MODID, "smoke_bar"),
                    (graphics, delta) -> {
                        Minecraft mc = Minecraft.getInstance();
                        if (mc.player == null || mc.options.hideGui || Payloads.level == 0) return;
                        int y = graphics.guiHeight() / 2 - 50;
                        graphics.fill(6, y, 16, y + 102, 0xAA000000);
                        graphics.fill(7, y + 101 - Payloads.smoke, 15, y + 101, 0xFFC8CDDC);
                        if (Payloads.charge > 0) {
                            graphics.fill(18, y + 101 - Payloads.charge * 100 / 40, 21, y + 101, 0xFFEE7023);
                        }
                        graphics.drawString(mc.font, "Smoke " + Payloads.smoke + "  Lv " + Payloads.level, 6, y + 106, 0xFFFFFF);
                        graphics.drawString(mc.font, Technique.values()[Payloads.technique].title, 6, y + 117, 0xC8CDDC);
                    });
        }
    }

    @EventBusSubscriber(modid = SmokeMod.MODID, value = Dist.CLIENT)
    public static final class Input {
        @SubscribeEvent
        public static void tick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            grab = edge(GRAB, grab, Powers.GRAB, Powers.DROP);
            push = edge(PUSH, push, Powers.PUSH, Powers.PUSH_END);
            slam = edge(SLAM, slam, Powers.SLAM, Powers.SLAM_END);
            while (FLY.consumeClick()) send(Powers.FLY, 0);
            while (USE.consumeClick()) send(Powers.USE, 0);
            while (NEXT.consumeClick()) send(Powers.NEXT, 0);
        }

        @SubscribeEvent
        public static void scroll(InputEvent.MouseScrollingEvent event) {
            if (grab && Payloads.grabbing) {
                send(Powers.SCROLL, (int) Math.signum(event.getScrollDeltaY()));
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void click(InputEvent.InteractionKeyMappingTriggered event) {
            if (grab && Payloads.grabbing && (event.isUseItem() || event.isAttack())) {
                send(Powers.THROW, 0);
                event.setSwingHand(true);
                event.setCanceled(true);
            }
        }
    }
}
