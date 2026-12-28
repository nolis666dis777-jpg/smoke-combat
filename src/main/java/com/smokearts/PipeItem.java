package com.smokearts;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

/** Right-click uses the chosen technique. Sneak + right-click picks the next one. */
public class PipeItem extends Item {
    public PipeItem() {
        super(new Item.Properties().stacksTo(1).attributes(ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 7.0,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.8,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build()));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            Technique[] all = Technique.values();
            int index = Math.floorMod(sp.getPersistentData().getInt("smokearts_tech"), all.length);
            if (sp.isShiftKeyDown()) {
                index = (index + 1) % all.length;
                sp.getPersistentData().putInt("smokearts_tech", index);
                sp.displayClientMessage(Component.literal(
                        all[index].title + " (" + all[index].cost + " smoke)"), true);
            } else {
                if (Progress.hasPower(sp)) {
                    Powers.click(sp);
                } else {
                    sp.displayClientMessage(Component.literal("You need a Black Lung first."), true);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
