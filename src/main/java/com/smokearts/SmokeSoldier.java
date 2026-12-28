package com.smokearts;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.UUID;

public class SmokeSoldier extends PathfinderMob {
    private UUID owner;
    private int life = 600; // 30 seconds

    public SmokeSoldier(EntityType<? extends SmokeSoldier> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    public void setOwner(Player player) {
        owner = player.getUUID();
    }

    public boolean isOwnedBy(Player player) {
        return player.getUUID().equals(owner);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
    }

    private boolean valid(LivingEntity e) {
        return e != null && e.isAlive() && e != this && !(e instanceof SmokeSoldier)
                && !e.getUUID().equals(owner) && distanceToSqr(e) < 576;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        Player boss = owner == null ? null : level.getPlayerByUUID(owner);
        if (--life <= 0 || boss == null) {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 30, 0.3, 0.6, 0.3, 0.02);
            discard();
            return;
        }
        if (tickCount % 10 != 0) return;

        // Priority: what the owner hit, who hit the owner, then nearby monsters.
        LivingEntity target = boss.getLastHurtMob();
        if (!valid(target)) target = boss.getLastHurtByMob();
        if (!valid(target)) target = getTarget();
        if (!valid(target)) {
            target = level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(12),
                            m -> m instanceof Enemy && !(m instanceof Creeper) && valid(m))
                    .stream().findFirst().orElse(null);
        }
        setTarget(target);
        if (target == null && distanceToSqr(boss) > 16) {
            getNavigation().moveTo(boss, 1.2);
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
