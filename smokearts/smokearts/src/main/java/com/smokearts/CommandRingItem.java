package com.smokearts;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Orders for your clones: look at a foe to attack it, otherwise cycle orders. Sneak to dismiss. */
public class CommandRingItem extends Item {
    public CommandRingItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p) {
            var clones = Abilities.clonesOf(p);
            String message;
            if (clones.isEmpty()) {
                message = "You have no clones.";
            } else if (p.isShiftKeyDown()) {
                clones.forEach(SmokeSoldier::discard);
                message = "Clones dismissed.";
            } else {
                Vec3 start = p.getEyePosition();
                Vec3 end = p.pick(32, 1.0F, false).getLocation();
                EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, start, end,
                        new AABB(start, end).inflate(1),
                        e -> e instanceof LivingEntity && !(e instanceof SmokeSoldier) && e.isAlive(), 1024);
                if (hit != null) {
                    LivingEntity target = (LivingEntity) hit.getEntity();
                    clones.forEach(c -> c.attack(target));
                    message = "Attack " + target.getName().getString();
                } else {
                    SmokeSoldier.Order[] orders = SmokeSoldier.Order.values();
                    SmokeSoldier.Order next = orders[(clones.get(0).order().ordinal() + 1) % orders.length];
                    clones.forEach(c -> c.order(next));
                    message = "Order: " + next;
                }
            }
            p.displayClientMessage(Component.literal(message), true);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}
