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
    private static final KeyMapping POWER = new KeyMapping("key.smokearts.use", GLFW.GLFW_KEY_R, CATEGORY);
    static final KeyMapping WHEEL = new KeyMapping("key.smokearts.wheel", GLFW.GLFW_KEY_Z, CATEGORY);
    private static final KeyMapping TREE = new KeyMapping("key.smokearts.tree", GLFW.GLFW_KEY_K, CATEGORY);
    private static boolean held;

    static void send(int code, int value) {
        PacketDistributor.sendToServer(new Payloads.Action(code, value));
    }

    @EventBusSubscriber(modid = SmokeMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(POWER);
            event.register(WHEEL);
            event.register(TREE);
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
            boolean down = POWER.isDown();
            if (down != held) send(down ? Powers.PRESS : Powers.RELEASE, 0);
            held = down;
            while (TREE.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new SkillTreeScreen());
            }
            while (WHEEL.consumeClick()) {
                if (mc.screen == null && Payloads.level > 0) mc.setScreen(new WheelScreen());
            }
        }

        @SubscribeEvent
        public static void scroll(InputEvent.MouseScrollingEvent event) {
            if (Payloads.grabbing) {
                send(Powers.SCROLL, (int) Math.signum(event.getScrollDeltaY()));
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void click(InputEvent.InteractionKeyMappingTriggered event) {
            if (Payloads.grabbing && (event.isUseItem() || event.isAttack())) {
                send(Powers.THROW, 0);
                event.setSwingHand(true);
                event.setCanceled(true);
            }
        }
    }
}
