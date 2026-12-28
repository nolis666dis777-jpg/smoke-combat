package com.smokearts;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Consume it once to gain smoke powers for good. */
public class BlackLungItem extends Item {
    public BlackLungItem(Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.EAT;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p && Progress.hasPower(p)) {
            p.displayClientMessage(Component.literal("You already have smoke powers."), true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer p && !Progress.hasPower(p)) {
            Progress.grant(p);
            p.serverLevel().sendParticles(SmokeMod.WISP.get(),
                    p.getX(), p.getY() + 1, p.getZ(), 120, 0.6, 0.9, 0.6, 0.03);
            p.sendSystemMessage(Component.literal("The smoke fills your lungs. You can control it now."));
            stack.consume(1, entity);
        }
        return stack;
    }
}
