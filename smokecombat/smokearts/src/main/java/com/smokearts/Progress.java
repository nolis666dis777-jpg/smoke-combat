package com.smokearts;

import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import com.mojang.brigadier.arguments.IntegerArgumentType;

/** Skill levels: you gain experience by spending smoke. Kept after death. */
public final class Progress {
    static final int MAX_LEVEL = 10;
    private static final int PER_LEVEL = 150;

    private static int xp(ServerPlayer p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt("smokearts_xp");
    }

    private static void setXp(ServerPlayer p, int xp) {
        CompoundTag kept = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.putInt("smokearts_xp", xp);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    static boolean hasPower(ServerPlayer p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean("smokearts_power");
    }

    static void grant(ServerPlayer p) {
        CompoundTag kept = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.putBoolean("smokearts_power", true);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
    }

    static int level(ServerPlayer p) {
        return Math.min(MAX_LEVEL, 1 + xp(p) / PER_LEVEL);
    }

    /** Damage multiplier: +8% per level. */
    static float power(ServerPlayer p) {
        return 1.0F + 0.08F * (level(p) - 1);
    }

    static boolean unlocked(ServerPlayer p, String name, int needed) {
        if (p.getAbilities().instabuild || level(p) >= needed) return true;
        p.displayClientMessage(Component.literal(name + " unlocks at level " + needed), true);
        return false;
    }

    static void gain(ServerPlayer p, int amount) {
        int before = level(p);
        setXp(p, Math.min(PER_LEVEL * (MAX_LEVEL - 1), xp(p) + amount));
        if (level(p) > before) {
            p.sendSystemMessage(Component.literal("Smoke Combat level " + level(p) + "!"));
            if (level(p) >= MAX_LEVEL) {
                p.sendSystemMessage(Component.literal("Logia body unlocked: attacks may pass through you."));
            }
        }
    }

    private static final int USES_PER_RANK = 15;

    static int uses(ServerPlayer p, Technique t) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getInt("smokearts_use_" + t.name());
    }

    /** Each power has its own rank, 1 to 5, raised by using it. */
    static int rank(int uses) {
        return Math.min(5, 1 + uses / USES_PER_RANK);
    }

    static void used(ServerPlayer p, Technique t) {
        int before = uses(p, t);
        CompoundTag kept = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.putInt("smokearts_use_" + t.name(), before + 1);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        if (rank(before + 1) > rank(before)) {
            p.sendSystemMessage(Component.literal(t.title + " reached rank " + rank(before + 1) + "!"));
        }
    }

    /** 5% cheaper per rank. Full-bar moves always need the full bar. */
    static int cost(ServerPlayer p, Technique t) {
        return t.cost >= 100 ? t.cost : Math.round(t.cost * (1.0F - 0.05F * (rank(uses(p, t)) - 1)));
    }

    /** 10% shorter per rank. */
    static int cooldown(ServerPlayer p, Technique t) {
        return Math.round(t.cooldown * (1.0F - 0.1F * (rank(uses(p, t)) - 1)));
    }

    static Payloads.Tree tree(ServerPlayer p) {
        return new Payloads.Tree(xp(p), java.util.Arrays.stream(Technique.values()).map(t -> uses(p, t)).toList());
    }

    /** /smokecombat level <1-10>, for operators and testing. */
    static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("smokecombat").requires(s -> s.hasPermission(2))
                .then(Commands.literal("level")
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, MAX_LEVEL))
                                .executes(context -> {
                                    int level = IntegerArgumentType.getInteger(context, "level");
                                    ServerPlayer target = context.getSource().getPlayerOrException();
                                    grant(target);
                                    setXp(target, (level - 1) * PER_LEVEL);
                                    return 1;
                                }))));
    }
}
