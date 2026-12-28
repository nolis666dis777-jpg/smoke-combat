package com.smokearts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.List;

public final class Abilities {
    private static final int MAX = 100;
    private static final List<Jail> JAILS = new ArrayList<>();
    private static final List<Clock> CLOCKS = new ArrayList<>();

    private static final class Clock {
        final ServerLevel level;
        final ServerPlayer owner;
        final Vec3 at;
        int ticks = 400;

        Clock(ServerLevel level, ServerPlayer owner, Vec3 at) {
            this.level = level;
            this.owner = owner;
            this.at = at;
        }
    }

    private static final class Jail {
        final LivingEntity target;
        final Vec3 center;
        int ticks = 160;

        Jail(LivingEntity target) {
            this.target = target;
            this.center = target.position();
        }
    }

    public static int smoke(ServerPlayer p) {
        return p.getPersistentData().contains("smokearts_smoke")
                ? p.getPersistentData().getInt("smokearts_smoke") : MAX;
    }

    public static void setSmoke(ServerPlayer p, int value) {
        p.getPersistentData().putInt("smokearts_smoke", Math.max(0, Math.min(MAX, value)));
    }

    public static void use(ServerPlayer p, Technique t, Item pipe) {
        if (!Progress.hasPower(p)) {
            p.displayClientMessage(Component.literal("You need a Black Lung first."), true);
            return;
        }
        if (p.getCooldowns().isOnCooldown(pipe)) return;
        if (!Progress.unlocked(p, t.title, t.level)) return;
        boolean free = p.getAbilities().instabuild;
        if (!free && smoke(p) < Progress.cost(p, t)) {
            p.displayClientMessage(Component.literal("Not enough smoke. Light up a cigarette or cigar."), true);
            return;
        }
        ServerLevel level = p.serverLevel();
        boolean worked = switch (t) {
            case FIST -> fist(level, p);
            case SCREEN -> screen(level, p);
            case WALL -> wall(level, p);
            case RIDE -> ride(level, p);
            case JAIL -> jail(level, p);
            case SOLDIERS -> soldiers(level, p, 4, 600, null);
            case BLADES -> blades(level, p);
            case SENSE -> sense(level, p);
            case CLOCK -> clock(level, p);
            default -> false; // hold-style powers live in Powers
        };
        if (!worked) return;
        if (!free) {
            int cost = Progress.cost(p, t);
            setSmoke(p, smoke(p) - cost);
            Progress.gain(p, cost);
        }
        p.getCooldowns().addCooldown(pipe, Progress.cooldown(p, t));
        Progress.used(p, t);
        level.playSound(null, p.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.6F, 0.7F);
    }

    private static LivingEntity lookTarget(ServerPlayer p, double range) {
        Vec3 start = p.getEyePosition();
        Vec3 end = p.pick(range, 1.0F, false).getLocation(); // stops at walls
        AABB box = new AABB(start, end).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, start, end, box,
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator()
                        && !(e instanceof SmokeSoldier s && s.isOwnedBy(p)),
                range * range);
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    private static void puff(ServerLevel level, Vec3 at, int count, double spread) {
        level.sendParticles(SmokeMod.WISP.get(), at.x, at.y, at.z,
                count, spread, spread, spread, 0.01);
    }

    private static boolean fist(ServerLevel level, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        for (double d = 1.5; d <= 12; d += 0.6) {
            Vec3 at = p.getEyePosition().add(look.scale(d));
            level.sendParticles(SmokeMod.WISP.get(), at.x, at.y, at.z, 6, 0.2, 0.2, 0.2, 0.01);
        }
        LivingEntity target = lookTarget(p, 12);
        if (target != null) {
            target.hurt(level.damageSources().playerAttack(p), 9.0F * Progress.power(p));
            target.knockback(1.5, -look.x, -look.z);
        }
        return true;
    }

    private static boolean screen(ServerLevel level, ServerPlayer p) {
        puff(level, p.position().add(0, 1, 0), 400, 3.0);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 160, 0, false, false));
        Veil.start(p, 160);
        clonesOf(p).forEach(c -> c.hideName(160));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(7))) {
            if (e == p || e instanceof SmokeSoldier) continue;
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 120));
            if (e instanceof Mob mob) mob.setTarget(null);
        }
        return true;
    }

    private static void place(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).isAir()) {
            level.setBlockAndUpdate(pos, SmokeMod.SOLID_SMOKE.get().defaultBlockState());
            puff(level, Vec3.atCenterOf(pos), 3, 0.3);
        }
    }

    private static boolean wall(ServerLevel level, ServerPlayer p) {
        Direction facing = p.getDirection();
        Direction side = facing.getClockWise();
        BlockPos base = p.blockPosition().relative(facing, 3);
        for (int w = -2; w <= 2; w++) {
            for (int h = 0; h < 3; h++) place(level, base.relative(side, w).above(h));
        }
        return true;
    }

    private static boolean ride(ServerLevel level, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * 1.6, look.y * 1.0 + 0.6, look.z * 1.6);
        p.hurtMarked = true; // sends the new velocity to the client
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0, false, false));
        puff(level, p.position(), 60, 0.6);
        return true;
    }

    private static boolean jail(ServerLevel level, ServerPlayer p) {
        LivingEntity target = lookTarget(p, 20);
        if (target == null) {
            p.displayClientMessage(Component.literal("Look at a target."), true);
            return false;
        }
        JAILS.add(new Jail(target));
        return true;
    }

    public static List<SmokeSoldier> clonesOf(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(SmokeSoldier.class, p.getBoundingBox().inflate(64),
                c -> c.isOwnedBy(p));
    }

    private static boolean soldiers(ServerLevel level, ServerPlayer p, int count, int life, Vec3 clock) {
        clonesOf(p).forEach(SmokeSoldier::discard); // one squad at a time
        for (int i = 0; i < count; i++) {
            SmokeSoldier s = SmokeMod.SOLDIER.get().create(level);
            if (s == null) return false;
            double angle = Math.PI * 2 * i / count;
            Vec3 offset = new Vec3(Math.cos(angle) * 2, 0, Math.sin(angle) * 2);
            Vec3 at = p.position().add(offset);
            s.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
            if (!level.noCollision(s)) s.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
            s.copy(p, offset, life, clock);
            level.addFreshEntity(s);
            puff(level, at.add(0, 1, 0), 30, 0.4);
        }
        return true;
    }

    /** Kurono-style: smoke hardened into blades, hitting everything in a narrow cone. */
    private static boolean blades(ServerLevel level, ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        for (int angle = -12; angle <= 12; angle += 12) {
            Vec3 dir = look.yRot((float) Math.toRadians(angle));
            for (double d = 1; d < 14; d += 0.5) puff(level, eye.add(dir.scale(d)), 1, 0.02);
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(14))) {
            if (e == p || (e instanceof SmokeSoldier s && s.isOwnedBy(p))) continue;
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            if (to.length() < 14 && to.normalize().dot(look) > 0.96 && p.hasLineOfSight(e)) {
                e.hurt(level.damageSources().playerAttack(p), 7.0F * Progress.power(p));
            }
        }
        return true;
    }

    private static boolean sense(ServerLevel level, ServerPlayer p) {
        puff(level, p.position().add(0, 0.5, 0), 200, 6.0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(20))) {
            if (e != p && !(e instanceof SmokeSoldier)) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120));
        }
        return true;
    }

    /** Mok-style: clones last while you stay near the clock, and air thins around it. */
    private static boolean clock(ServerLevel level, ServerPlayer p) {
        Vec3 at = p.position();
        CLOCKS.add(new Clock(level, p, at));
        return soldiers(level, p, 3, 400, at);
    }

    private static void tickClocks() {
        CLOCKS.removeIf(c -> {
            if (--c.ticks <= 0 || c.owner.isRemoved() || c.owner.serverLevel() != c.level
                    || c.owner.position().distanceToSqr(c.at) > 256) return true;
            if (c.ticks % 5 == 0) {
                Vec3 mid = c.at.add(0, 2.8, 0);
                for (int k = 0; k < 16; k++) {
                    double a = Math.PI * 2 * k / 16;
                    puff(c.level, mid.add(Math.cos(a), Math.sin(a), 0), 1, 0);
                }
                double hand = -c.ticks * Math.PI / 100;
                for (double r = 0; r < 0.9; r += 0.3) {
                    puff(c.level, mid.add(Math.cos(hand) * r, Math.sin(hand) * r, 0), 1, 0);
                }
            }
            if (c.ticks % 20 == 0) {
                AABB area = new AABB(c.at, c.at).inflate(8);
                for (Mob mob : c.level.getEntitiesOfClass(Mob.class, area, m -> !(m instanceof SmokeSoldier))) {
                    mob.hurt(c.level.damageSources().magic(), 1.0F);
                    mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30));
                }
                for (var other : c.level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, area,
                        o -> o != c.owner && !o.getAbilities().invulnerable)) {
                    other.hurt(c.level.damageSources().magic(), 1.0F);
                }
            }
            return false;
        });
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (p.tickCount % 4 == 0 && !p.isInvisible()
                && (p.getMainHandItem().getItem() instanceof CigarItem || p.getMainHandItem().is(SmokeMod.PIPE.get()))) {
            Vec3 tip = p.getEyePosition().add(p.getLookAngle().scale(0.6))
                    .add(Vec3.directionFromRotation(0, p.getYRot() + 90).scale(0.3)).add(0, -0.25, 0);
            p.serverLevel().sendParticles(SmokeMod.WISP.get(), tip.x, tip.y, tip.z, 0, 0, 1, 0, 0.02);
        }
        if (p.tickCount % 10 != 0 || !Progress.hasPower(p)) return;
        // No free refills: smoke cigarettes or cigars, or keep the pipe in hand.
        if (p.getMainHandItem().is(SmokeMod.PIPE.get()) || p.getOffhandItem().is(SmokeMod.PIPE.get())) {
            setSmoke(p, smoke(p) + 1);
        }
        if (p.getMainHandItem().is(SmokeMod.PIPE.get())) {
            int i = Math.floorMod(p.getPersistentData().getInt("smokearts_tech"), Technique.values().length);
            p.displayClientMessage(Component.literal(
                    Technique.values()[i].title + " | Smoke " + smoke(p) + "/" + MAX), true);
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        tickClocks();
        JAILS.removeIf(j -> {
            if (!j.target.isAlive() || j.target.isRemoved() || --j.ticks <= 0) return true;
            if (j.target.position().distanceToSqr(j.center) > 1.0) {
                j.target.teleportTo(j.center.x, j.center.y, j.center.z);
            }
            j.target.setDeltaMovement(Vec3.ZERO);
            if (j.ticks % 4 == 0 && j.target.level() instanceof ServerLevel level) {
                for (int k = 0; k < 12; k++) {
                    double a = Math.PI * 2 * k / 12;
                    for (double h = 0; h <= 2.5; h += 0.8) {
                        level.sendParticles(SmokeMod.WISP.get(), j.center.x + Math.cos(a) * 1.3,
                                j.center.y + h, j.center.z + Math.sin(a) * 1.3, 2, 0.05, 0.2, 0.05, 0);
                    }
                }
            }
            return false;
        });
    }
}
