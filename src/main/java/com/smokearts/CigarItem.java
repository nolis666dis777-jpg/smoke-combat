package com.smokearts;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

public class CigarItem extends Item {
    private final int refill;

    public CigarItem(Properties properties, int refill) {
        super(properties);
        this.refill = refill;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer p) {
            Abilities.setSmoke(p, Abilities.smoke(p) + refill);
            if (Progress.hasPower(p)) Progress.gain(p, refill >= 60 ? 25 : 15);
            ((ServerLevel) level).sendParticles(SmokeMod.WISP.get(),
                    p.getX(), p.getEyeY(), p.getZ(), 30, 0.4, 0.3, 0.4, 0.02);
        }
        stack.consume(1, entity);
        return stack;
    }
}
