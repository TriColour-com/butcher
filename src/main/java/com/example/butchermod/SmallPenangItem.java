package com.example.butchermod;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Right-click to summon a flying pencil defender that circles and protects its owner. */
public class SmallPenangItem extends Item {
    private static final int MAX_COMPANIONS = 3;

    public SmallPenangItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) summonDefender(level, player, stack, hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Also allow activation while clicking a block; the defender no longer plants itself. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (!level.isClientSide) summonDefender(level, player, context.getItemInHand(), context.getHand());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void summonDefender(Level level, Player player, ItemStack stack, InteractionHand hand) {
        java.util.List<SmallPenangEntity> activeDefenders = level.getEntitiesOfClass(SmallPenangEntity.class,
                player.getBoundingBox().inflate(64.0), entity -> entity.isAlive() && entity.isOwnedBy(player));
        if (activeDefenders.size() >= MAX_COMPANIONS) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal("All 3 pencil defenders are already active."), true);
            return;
        }

        boolean[] usedSlots = new boolean[MAX_COMPANIONS];
        for (SmallPenangEntity activeDefender : activeDefenders) {
            usedSlots[activeDefender.getOrbitSlot()] = true;
        }
        int freeSlot = 0;
        while (freeSlot < MAX_COMPANIONS && usedSlots[freeSlot]) freeSlot++;

        SmallPenangEntity defender = ButcherMod.SMALL_PENANG.get().create(level);
        if (defender == null) return;
        defender.setDefenderOwner(player, freeSlot);
        defender.moveTo(player.getX(), player.getY() + 1.2, player.getZ(), player.getYRot(), 0);
        if (level.addFreshEntity(defender)) {
            level.playSound(null, player.blockPosition(), SoundEvents.WOOD_PLACE,
                    SoundSource.PLAYERS, 0.9F, 1.35F);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
    }
}
