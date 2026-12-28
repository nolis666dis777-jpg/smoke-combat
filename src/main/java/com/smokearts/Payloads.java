package com.smokearts;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class Payloads {
    /** Client side copy of what the HUD shows. */
    static int smoke = 100;
    static int charge;
    static boolean grabbing;
    static int level; // 0 means no powers yet
    static int technique;
    static int xp;
    static java.util.List<Integer> uses = java.util.List.of();

    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(SmokeMod.MODID, name));
    }

    /** A key press, sent to the server. */
    public record Action(int code, int value) implements CustomPacketPayload {
        public static final Type<Action> TYPE = Payloads.type("action");
        public static final StreamCodec<ByteBuf, Action> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Action::code, ByteBufCodecs.VAR_INT, Action::value, Action::new);

        @Override
        public Type<Action> type() {
            return TYPE;
        }
    }

    public record Tree(int xp, java.util.List<Integer> uses) implements CustomPacketPayload {
        public static final Type<Tree> TYPE = Payloads.type("tree");
        public static final StreamCodec<ByteBuf, Tree> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Tree::xp, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Tree::uses,
                Tree::new);

        @Override
        public Type<Tree> type() {
            return TYPE;
        }
    }

    public record Hud(int smoke, int charge, boolean grabbing, int level, int technique) implements CustomPacketPayload {
        public static final Type<Hud> TYPE = Payloads.type("hud");
        public static final StreamCodec<ByteBuf, Hud> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Hud::smoke, ByteBufCodecs.VAR_INT, Hud::charge,
                ByteBufCodecs.BOOL, Hud::grabbing, ByteBufCodecs.VAR_INT, Hud::level,
                ByteBufCodecs.VAR_INT, Hud::technique, Hud::new);

        @Override
        public Type<Hud> type() {
            return TYPE;
        }
    }
}
