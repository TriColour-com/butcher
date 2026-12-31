package com.example.butchermod;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.BlockHitResult;

/** A throwable white chalk stub used by flying Small Penang defenders. */
public class ChalkProjectile extends ThrowableItemProjectile {
    public ChalkProjectile(EntityType<? extends ChalkProjectile> type, Level level) {
        super(type, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.WHITE_DYE;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!level().isClientSide && result.getEntity() instanceof LivingEntity target
                && target != getOwner() && target.isAlive()) {
            DamageSource source = level().damageSources().thrown(this, getOwner());
            target.hurt(source, 3.0F);
            playSound(SoundEvents.SNOW_HIT, 0.6F, 1.1F);
            spawnChalkParticles();
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide) spawnChalkParticles();
        discard();
    }

    private void spawnChalkParticles() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.WHITE_DYE)),
                    getX(), getY(), getZ(), 8, 0.12, 0.12, 0.12, 0.04);
        }
    }
}
