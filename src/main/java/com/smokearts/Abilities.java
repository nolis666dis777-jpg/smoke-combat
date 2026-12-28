package com.smokearts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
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
        if (p.getCooldowns().isOnCooldown(pipe)) return;
        boolean free = p.getAbilities().instabuild;
        if (!free && smoke(p) < t.cost) {
            p.displayClientMessage(Component.literal("Not enough smoke. Light a cigar."), true);
            return;
        }
        ServerLevel level = p.serverLevel();
        boolean worked = switch (t) {
            case FIST -> fist(level, p);
            case SCREEN -> screen(level, p);
            case WALL -> wall(level, p);
            case RIDE -> ride(level, p);
            case JAIL -> jail(level, p);
            case SOLDIERS -> soldiers(level, p);
        };
        if (!worked) return;
        if (!free) setSmoke(p, smoke(p) - t.cost);
        p.getCooldowns().addCooldown(pipe, t.cooldown);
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
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z,
                count, spread, spread, spread, 0.01);
    }

    private static boolean fist(ServerLevel level, ServerPlayer p) {
        Vec3 look = p.getLookAngle();
        for (double d = 1.5; d <= 12; d += 0.6) {
            Vec3 at = p.getEyePosition().add(look.scale(d));
            level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 6, 0.2, 0.2, 0.2, 0.01);
        }
        LivingEntity target = lookTarget(p, 12);
        if (target != null) {
            target.hurt(level.damageSources().playerAttack(p), 9.0F);
            target.knockback(1.5, -look.x, -look.z);
        }
        return true;
    }

    private static boolean screen(ServerLevel level, ServerPlayer p) {
        puff(level, p.position().add(0, 1, 0), 400, 3.0);
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 160));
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
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120));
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

    private static boolean soldiers(ServerLevel level, ServerPlayer p) {
        for (int i = 0; i < 4; i++) {
            SmokeSoldier s = SmokeMod.SOLDIER.get().create(level);
            if (s == null) return false;
            double angle = Math.PI / 2 * i;
            Vec3 at = p.position().add(Math.cos(angle) * 1.5, 0, Math.sin(angle) * 1.5);
            s.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
            s.setOwner(p);
            level.addFreshEntity(s);
            puff(level, at.add(0, 1, 0), 25, 0.4);
        }
        return true;
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        setSmoke(p, smoke(p) + 1);
        if (p.getMainHandItem().is(SmokeMod.PIPE.get())) {
            int i = Math.floorMod(p.getPersistentData().getInt("smokearts_tech"), Technique.values().length);
            p.displayClientMessage(Component.literal(
                    Technique.values()[i].title + " | Smoke " + smoke(p) + "/" + MAX), true);
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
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
                        level.sendParticles(ParticleTypes.SMOKE, j.center.x + Math.cos(a) * 1.3,
                                j.center.y + h, j.center.z + Math.sin(a) * 1.3, 2, 0.05, 0.2, 0.05, 0);
                    }
                }
            }
            return false;
        });
    }
}
