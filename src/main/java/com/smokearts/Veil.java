package com.smokearts;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tells every client which players are hidden inside a smoke screen. */
public record Veil(UUID id, int ticks) implements CustomPacketPayload {
    public static final Type<Veil> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SmokeMod.MODID, "veil"));
    public static final StreamCodec<ByteBuf, Veil> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Veil::id, ByteBufCodecs.VAR_INT, Veil::ticks, Veil::new);
    /** Client side: player id to the game time when the veil ends. */
    static final Map<UUID, Long> UNTIL = new HashMap<>();

    @Override
    public Type<Veil> type() {
        return TYPE;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (veil, context) ->
                UNTIL.put(veil.id(), context.player().level().getGameTime() + veil.ticks()));
        event.registrar("1").playToServer(Payloads.Action.TYPE, Payloads.Action.CODEC, (action, context) -> {
            if (context.player() instanceof ServerPlayer p) Powers.handle(p, action.code(), action.value());
        });
        event.registrar("1").playToClient(Payloads.Tree.TYPE, Payloads.Tree.CODEC, (tree, context) -> {
            Payloads.xp = tree.xp();
            Payloads.uses = tree.uses();
        });
        event.registrar("1").playToClient(Payloads.Hud.TYPE, Payloads.Hud.CODEC, (hud, context) -> {
            Payloads.smoke = hud.smoke();
            Payloads.charge = hud.charge();
            Payloads.grabbing = hud.grabbing();
            Payloads.level = hud.level();
            Payloads.technique = hud.technique();
        });
    }

    static void start(ServerPlayer player, int ticks) {
        PacketDistributor.sendToAllPlayers(new Veil(player.getUUID(), ticks));
    }
}
