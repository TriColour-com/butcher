package com.example.butchermod;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Right-click to summon one flying pencil guardian that circles and protects its owner. */
public class SmallPenangItem extends Item {
    public SmallPenangItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) summonOne(player, stack, hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!context.getLevel().isClientSide) {
            summonOne(player, context.getItemInHand(), context.getHand());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    private void summonOne(Player player, ItemStack stack, InteractionHand hand) {
        int current = SmallPenangEntity.countOwned(player.level(), player);
        if (current >= SmallPenangEntity.MAX_COMPANIONS) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "All 3 pencil defenders are already active."), true);
            return;
        }
        int created = SmallPenangEntity.summonForOwner(player, current + 1);
        if (created > 0) {
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
    }
}
