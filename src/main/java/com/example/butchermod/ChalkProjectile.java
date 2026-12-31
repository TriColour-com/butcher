package com.example.butchermod;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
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


    /** Chalk passes through players and all pencil allies; it only collides with valid hostile targets. */
    @Override
    protected boolean canHitEntity(Entity entity) {
        if (!super.canHitEntity(entity)) return false;
        if (!(entity instanceof LivingEntity living)) return false;
        if (!(getOwner() instanceof SmallPenangEntity defender)) return false;
        LivingEntity defendedOwner = defender.getDefendedEntity();
        return SmallPenangEntity.isChalkTarget(living, defendedOwner);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!level().isClientSide && result.getEntity() instanceof LivingEntity target
                && getOwner() instanceof SmallPenangEntity defender
                && SmallPenangEntity.isChalkTarget(target, defender.getDefendedEntity())) {
            DamageSource source = level().damageSources().thrown(this, defender);
            boolean damaged = target.hurt(source, 3.0F);
            level().playSound(null, getX(), getY(), getZ(), ButcherSounds.PENCIL_CHALK_HIT.get(),
                    SoundSource.HOSTILE, damaged ? 1.0F : 0.72F, 0.94F + random.nextFloat() * 0.16F);
            spawnChalkParticles();
        }
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide) {
            level().playSound(null, getX(), getY(), getZ(), ButcherSounds.PENCIL_CHALK_HIT.get(),
                    SoundSource.HOSTILE, 0.72F, 1.15F);
            spawnChalkParticles();
        }
        discard();
    }

    private void spawnChalkParticles() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.WHITE_DYE)),
                    getX(), getY(), getZ(), 8, 0.12, 0.12, 0.12, 0.04);
        }
    }
}
