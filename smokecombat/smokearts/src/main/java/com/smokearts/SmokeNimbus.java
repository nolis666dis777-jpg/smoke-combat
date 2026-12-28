package com.smokearts;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A rideable smoke cloud. Move forward to fly where you look, sneak to hop off. */
public class SmokeNimbus extends Mob {
    public SmokeNimbus(EntityType<? extends SmokeNimbus> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > 5 && getPassengers().isEmpty()) discard();
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        setRot(rider.getYRot(), 0);
        yRotO = yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        double pitch = Math.toRadians(rider.getXRot());
        return new Vec3(rider.xxa * 0.5, -Math.sin(pitch) * rider.zza, Math.cos(pitch) * rider.zza);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return 0.12F;
    }

    @Override
    public void travel(Vec3 input) {
        if (getControllingPassenger() != null && isControlledByLocalInstance()) {
            moveRelative(getSpeed(), input);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.85));
        } else {
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
