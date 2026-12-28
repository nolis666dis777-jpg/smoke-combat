package com.smokearts;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Hold-key smoke powers. All of this runs on the server. */
public final class Powers {
    static final int PRESS = 0, RELEASE = 1, SCROLL = 2, THROW = 3, SELECT = 4, TREE = 5;

    private static final class State {
        LivingEntity held;
        double distance;
        int charge = -1; // -1 means not charging
        int slam;
        boolean riding;
        final List<LivingEntity> lifted = new ArrayList<>();
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static State state(ServerPlayer p) {
        return STATES.computeIfAbsent(p.getUUID(), id -> new State());
    }

    private static boolean pay(ServerPlayer p, int cost) {
        if (p.getAbilities().instabuild) return true;
        if (Abilities.smoke(p) < cost) return false;
        Abilities.setSmoke(p, Abilities.smoke(p) - cost);
        Progress.gain(p, cost);
        return true;
    }

    private static void puff(ServerPlayer p, Vec3 at, int count, double spread) {
        p.serverLevel().sendParticles(SmokeMod.WISP.get(), at.x, at.y, at.z, count, spread, spread, spread, 0.02);
    }

    private static boolean movable(ServerPlayer p, LivingEntity e) {
        return e != p && e.isAlive() && !e.isSpectator() && e.getMaxHealth() <= 150
                && !(e instanceof SmokeSoldier s && s.isOwnedBy(p));
    }

    static void handle(ServerPlayer p, int code, int value) {
        if (p.isSpectator() || !p.isAlive() || !Progress.hasPower(p)) return;
        State s = state(p);
        switch (code) {
            case PRESS -> press(p);
            case RELEASE -> release(p);
            case SCROLL -> s.distance = Math.max(2, Math.min(20, s.distance + Integer.signum(value)));
            case THROW -> {
                if (s.held != null) {
                    s.held.setDeltaMovement(p.getLookAngle().scale(2.5));
                    s.held.hurtMarked = true;
                    s.held.hurt(p.damageSources().playerAttack(p), 6.0F * Progress.power(p));
                    s.held = null;
                }
            }
            case SELECT -> {
                if (value >= 0 && value < Technique.values().length) {
                    release(p); // finish whatever the old power was doing
                    p.getPersistentData().putInt("smokearts_tech", value);
                }
            }
            case TREE -> PacketDistributor.sendToPlayer(p, Progress.tree(p));
            default -> { }
        }
    }

    /** Start the selected power. */
    static void press(ServerPlayer p) {
        Technique t = selected(p);
        switch (t) {
            case GRAB -> grab(p, state(p));
            case BURST -> {
                if (Progress.unlocked(p, t.title, t.level)) state(p).charge = 0;
            }
            case SLAM -> {
                if (Progress.unlocked(p, t.title, t.level)) lift(p, state(p));
            }
            case FLIGHT -> nimbus(p);
            default -> Abilities.use(p, t, SmokeMod.PIPE.get());
        }
    }

    /** Finish a held power. Does nothing for one-shot powers. */
    static void release(ServerPlayer p) {
        State s = state(p);
        s.held = null;
        push(p, s);
        if (s.slam > 0) slam(p, s);
    }

    /** The pipe has no key release, so a second click ends a held power. */
    static void click(ServerPlayer p) {
        State s = state(p);
        if (s.held != null || s.charge >= 0 || s.slam > 0) release(p);
        else press(p);
    }

    private static Technique selected(ServerPlayer p) {
        Technique[] all = Technique.values();
        return all[Math.floorMod(p.getPersistentData().getInt("smokearts_tech"), all.length)];
    }

    private static void grab(ServerPlayer p, State s) {
        Vec3 start = p.getEyePosition();
        Vec3 end = p.pick(20, 1.0F, false).getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, start, end, new AABB(start, end).inflate(1),
                e -> e instanceof LivingEntity living && movable(p, living), 400);
        if (hit != null && pay(p, Progress.cost(p, Technique.GRAB))) {
            Progress.used(p, Technique.GRAB);
            s.held = (LivingEntity) hit.getEntity();
            s.distance = Math.max(3, p.distanceTo(s.held));
        }
    }

    private static void push(ServerPlayer p, State s) {
        if (s.charge < 0) return;
        int charge = s.charge;
        s.charge = -1;
        if (!pay(p, Progress.cost(p, Technique.BURST) + charge / 2)) return;
        Progress.used(p, Technique.BURST);
        double radius = 4 + charge * 0.2;
        for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(radius), e -> movable(p, e))) {
            Vec3 away = e.position().subtract(p.position()).normalize();
            e.hurt(p.damageSources().playerAttack(p), (4.0F + charge / 5.0F) * Progress.power(p));
            e.setDeltaMovement(away.x * (1 + charge * 0.05), 0.5, away.z * (1 + charge * 0.05));
            e.hurtMarked = true;
        }
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            puff(p, p.position().add(Math.cos(a) * radius * 0.7, 0.6, Math.sin(a) * radius * 0.7), 4, 0.3);
        }
    }

    private static void lift(ServerPlayer p, State s) {
        if (s.slam > 0 || !p.onGround() || !pay(p, Progress.cost(p, Technique.SLAM))) return;
        Progress.used(p, Technique.SLAM);
        s.lifted.addAll(p.serverLevel().getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(6), e -> movable(p, e)));
        s.slam = 60;
    }

    private static void slam(ServerPlayer p, State s) {
        for (LivingEntity e : s.lifted) {
            if (!e.isAlive() || e.level() != p.level()) continue;
            e.setDeltaMovement(0, -2.5, 0);
            e.hurtMarked = true;
            e.hurt(p.damageSources().playerAttack(p), 8.0F * Progress.power(p));
            puff(p, e.position(), 20, 0.7);
        }
        s.lifted.clear();
        s.slam = 0;
    }

    /** Summon the nimbus and hop on, or dismiss it. */
    private static void nimbus(ServerPlayer p) {
        if (p.getVehicle() instanceof SmokeNimbus cloud) {
            cloud.discard();
            return;
        }
        Technique t = Technique.FLIGHT;
        if (p.isPassenger() || !Progress.unlocked(p, t.title, t.level)) return;
        SmokeNimbus cloud = SmokeMod.NIMBUS.get().create(p.serverLevel());
        if (cloud == null || !pay(p, Progress.cost(p, t))) return;
        cloud.moveTo(p.getX(), p.getY() + 0.2, p.getZ(), p.getYRot(), 0);
        p.serverLevel().addFreshEntity(cloud);
        p.startRiding(cloud, true);
        Progress.used(p, t);
        puff(p, p.position(), 40, 0.6);
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        State s = state(p);
        if (s.charge >= 0 && s.charge < 40) {
            s.charge++;
            puff(p, p.position().add(0, 0.8, 0), 2, 0.8);
        }
        if (s.held != null) {
            if (!s.held.isAlive() || s.held.isRemoved() || s.held.level() != p.level()
                    || (p.tickCount % 10 == 0 && !pay(p, 3))) {
                s.held = null;
            } else {
                Vec3 goal = p.getEyePosition().add(p.getLookAngle().scale(s.distance))
                        .subtract(0, s.held.getBbHeight() / 2, 0);
                s.held.setDeltaMovement(goal.subtract(s.held.position()).scale(0.5));
                s.held.hurtMarked = true;
                s.held.fallDistance = 0;
                puff(p, s.held.position().add(0, s.held.getBbHeight() / 2, 0), 2, 0.5);
            }
        }
        if (s.slam > 0) {
            for (LivingEntity e : s.lifted) {
                if (!e.isAlive()) continue;
                e.setDeltaMovement(0, s.slam > 40 ? 0.25 : 0.0, 0);
                e.hurtMarked = true;
                puff(p, e.position(), 1, 0.3);
            }
            if (--s.slam == 0) slam(p, s);
        }
        if (p.getVehicle() instanceof SmokeNimbus cloud) {
            s.riding = true;
            p.fallDistance = 0;
            puff(p, cloud.position(), 1, 0.5);
            int drain = Math.max(2, 5 - Progress.rank(Progress.uses(p, Technique.FLIGHT)) / 2);
            if (p.tickCount % 10 == 0 && !pay(p, drain)) cloud.discard();
        } else if (s.riding) {
            s.riding = false; // hopped off or ran out: float down safely
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, false, false));
        }
        if (p.getPersistentData().getBoolean("smokearts_fly")) { // clean up the old flight mode
            p.getPersistentData().remove("smokearts_fly");
            if (!p.isCreative() && !p.isSpectator()) {
                p.getAbilities().mayfly = false;
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
            }
        }
        if (p.tickCount % 2 == 0) {
            PacketDistributor.sendToPlayer(p, new Payloads.Hud(
                    Abilities.smoke(p), Math.max(0, s.charge), s.held != null,
                    Progress.hasPower(p) ? Progress.level(p) : 0, selected(p).ordinal()));
        }
    }

    /** Passive smoke barrier: softens hits while you have smoke to spare. */
    public static void onDamage(LivingIncomingDamageEvent event) {
        // Level 10 Logia body: half of all attacks pass straight through you.
        if (event.getEntity() instanceof ServerPlayer p && Progress.hasPower(p)
                && Progress.level(p) >= Progress.MAX_LEVEL
                && event.getSource().getEntity() != null
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                && p.getRandom().nextBoolean()) {
            event.setCanceled(true);
            puff(p, p.position().add(0, 1, 0), 30, 0.4);
            return;
        }
        if (event.getEntity() instanceof ServerPlayer p && Progress.hasPower(p) && Abilities.smoke(p) >= 20) {
            event.setAmount(event.getAmount() * 0.7F);
            Abilities.setSmoke(p, Abilities.smoke(p) - 4);
            puff(p, p.position().add(0, 1, 0), 10, 0.4);
        }
    }
}
