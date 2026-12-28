package com.smokearts;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

/** A smoke clone that wears its owner's skin and gear. */
public class SmokeSoldier extends PathfinderMob {
    public enum Order { FOLLOW, MIMIC, STAY }

    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(SmokeSoldier.class, EntityDataSerializers.OPTIONAL_UUID);

    private Order order = Order.FOLLOW;
    private Vec3 offset = Vec3.ZERO;
    private Vec3 clock;
    private LivingEntity commanded;
    private int life = 600;
    private int hidden;

    public SmokeSoldier(EntityType<? extends SmokeSoldier> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty());
    }

    public UUID ownerId() {
        return entityData.get(OWNER).orElse(null);
    }

    public boolean isOwnedBy(Player player) {
        return player.getUUID().equals(ownerId());
    }

    public void copy(Player player, Vec3 offset, int life, Vec3 clock) {
        entityData.set(OWNER, Optional.of(player.getUUID()));
        this.offset = offset;
        this.life = life;
        this.clock = clock;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot == EquipmentSlot.BODY) continue;
            setItemSlot(slot, player.getItemBySlot(slot).copy());
            setDropChance(slot, 0.0F); // never drop copies
        }
        setCustomName(player.getName());
        setCustomNameVisible(true);
    }

    public Order order() {
        return order;
    }

    public void order(Order next) {
        order = next;
        commanded = null;
        setTarget(null);
        getNavigation().stop();
    }

    public void attack(LivingEntity target) {
        commanded = target;
        setTarget(target);
    }

    public void hideName(int ticks) {
        hidden = ticks;
        setCustomNameVisible(false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
    }

    private boolean valid(LivingEntity e) {
        return e != null && e.isAlive() && e != this && !(e instanceof SmokeSoldier)
                && !e.getUUID().equals(ownerId()) && distanceToSqr(e) < 1024;
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        Player boss = ownerId() == null ? null : level.getPlayerByUUID(ownerId());
        if (--life <= 0 || boss == null || (clock != null && boss.position().distanceToSqr(clock) > 256)) {
            level.sendParticles(SmokeMod.WISP.get(), getX(), getY() + 1, getZ(), 40, 0.3, 0.6, 0.3, 0.02);
            discard();
            return;
        }
        if (hidden > 0 && --hidden == 0) setCustomNameVisible(true);
        if (tickCount % 8 == 0) {
            level.sendParticles(SmokeMod.WISP.get(), getX(), getY() + 0.3, getZ(), 1, 0.2, 0.1, 0.2, 0);
        }

        if (!valid(commanded)) commanded = null;
        if (order == Order.MIMIC && commanded == null) {
            mimic(boss);
            return;
        }
        setPose(Pose.STANDING);
        setSprinting(false);

        LivingEntity target = commanded;
        if (target == null && order == Order.FOLLOW) {
            target = boss.getLastHurtMob();
            if (!valid(target)) target = boss.getLastHurtByMob();
            if (!valid(target)) target = getTarget();
            if (!valid(target) && tickCount % 10 == 0) {
                target = level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(12),
                                m -> m instanceof Enemy && !(m instanceof Creeper) && valid(m))
                        .stream().findFirst().orElse(null);
            }
        }
        setTarget(valid(target) ? target : null);
        if (getTarget() == null && order == Order.FOLLOW && tickCount % 10 == 0 && distanceToSqr(boss) > 16) {
            getNavigation().moveTo(boss, 1.3);
        }
    }

    /** Copies the owner's walk, sprint, crouch, jump, gaze and arm swings. */
    private void mimic(Player boss) {
        setTarget(null);
        getNavigation().stop();
        Vec3 spot = boss.position().add(offset);
        if (position().distanceToSqr(spot) > 144) teleportTo(spot.x, spot.y, spot.z);
        double dx = spot.x - getX();
        double dz = spot.z - getZ();
        if (dx * dx + dz * dz > 0.04) {
            double speed = boss.isSprinting() ? 1.3 : boss.isCrouching() ? 0.4 : 1.0;
            getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, speed);
        }
        setSprinting(boss.isSprinting());
        setPose(boss.isCrouching() ? Pose.CROUCHING : Pose.STANDING);
        if (onGround() && !boss.onGround() && boss.getDeltaMovement().y > 0) getJumpControl().jump();
        setYRot(boss.getYRot());
        setYBodyRot(boss.yBodyRot);
        setYHeadRot(boss.getYHeadRot());
        setXRot(boss.getXRot());
        if (boss.swinging && !swinging) swing(InteractionHand.MAIN_HAND);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
