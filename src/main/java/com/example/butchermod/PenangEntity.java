package com.example.butchermod;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A pencil that fights like the Butcher: rubber band instead of a hook, chalk instead of a cleaver. */
public class PenangEntity extends ButcherEntity {
    public PenangEntity(EntityType<? extends PenangEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public Vec3 handPosition(Vec3 feet, float yaw) {
        // The Blockbench right arm is mirrored onto Minecraft's right-hand side with the front-facing model flip.
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        return feet.add(-cos * 0.56 + sin * 0.03, 1.02, sin * 0.56 + cos * 0.03);
    }

    /** Texture index into the nine-expression pencil face atlas. */
    public int getMoodIndex() {
        if (hurtTime > 0) return 8;
        return switch (getState()) {
            case AIMING -> 0;
            case THROWN -> 3;
            case REELING -> 5;
            case EATING -> 6;
            case SLASHING, CHOPPING -> 7;
            case PUSHING -> 4;
            default -> (tickCount / 90) % 2 == 0 ? 1 : 2;
        };
    }

    @Override
    protected SoundEvent getHarpoonLaunchSound() {
        return SoundEvents.SLIME_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getActionImpactSound() {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getPushImpactSound() {
        return SoundEvents.SLIME_BLOCK_HIT;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(new ItemStack(ButcherMod.SMALL_PENANG_ITEM.get()));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WOOD_PLACE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOD_BREAK;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState block) {
        playSound(SoundEvents.WOOD_STEP, 0.35F, 1.15F);
    }
}
