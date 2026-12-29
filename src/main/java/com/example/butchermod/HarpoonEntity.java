package com.example.butchermod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;

public class HarpoonEntity extends Projectile {
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(HarpoonEntity.class, EntityDataSerializers.INT);

    public static final int FLYING = 0, STUCK = 1, HOOKED = 2, RETURNING = 3;
    private static final EntityDataAccessor<Integer> PHASE =
            SynchedEntityData.defineId(HarpoonEntity.class, EntityDataSerializers.INT);

    @Nullable
    private LivingEntity hooked;
    private int phaseTicks;

    public HarpoonEntity(EntityType<? extends HarpoonEntity> type, Level level) {
        super(type, level);
        this.noCulling = true; // keep the chain visible when the tip is off screen
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER_ID, -1);
        entityData.define(PHASE, FLYING);
    }

    @Override
    public void setOwner(@Nullable Entity owner) {
        super.setOwner(owner);
        if (owner != null) entityData.set(OWNER_ID, owner.getId());
    }

    public int getOwnerId() {
        return entityData.get(OWNER_ID);
    }

    /** The mouth of the harpoon arm, shared by the throw, the return and the chain renderer. */
    public static Vec3 hand(Vec3 feet, float bodyYawRad) {
        double sin = Math.sin(bodyYawRad), cos = Math.cos(bodyYawRad);
        return feet.add(cos * 0.8 - sin * 0.9, 1.85, sin * 0.8 + cos * 0.9);
    }

    public int getPhase() {
        return entityData.get(PHASE);
    }

    private void setPhase(int phase) {
        entityData.set(PHASE, phase);
        phaseTicks = 0;
        setDeltaMovement(Vec3.ZERO);
        hasImpulse = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (getPhase() == FLYING) level().addParticle(ParticleTypes.CRIT, getX(), getY(), getZ(), 0, 0, 0);
            setPos(position().add(getDeltaMovement()));
            return;
        }
        if (!(getOwner() instanceof ButcherEntity butcher) || !butcher.isAlive() || tickCount > 300) {
            discard();
            return;
        }
        phaseTicks++;
        switch (getPhase()) {
            case FLYING -> {
                if (phaseTicks > 40 || distanceTo(butcher) > ButcherConfig.HARPOON_RANGE.get()) {
                    setPhase(RETURNING);
                    return;
                }
                HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
                if (hit.getType() != HitResult.Type.MISS) onHit(hit);
                if (getPhase() == FLYING) setPos(position().add(getDeltaMovement()));
            }
            case STUCK -> {
                if (phaseTicks > 12) setPhase(RETURNING);
            }
            case HOOKED -> pull(butcher);
            default -> {
                Vec3 back = hand(butcher.position(), butcher.yBodyRot * ((float) Math.PI / 180F))
                        .subtract(position());
                if (back.length() < 2.0) {
                    butcher.playSound(SoundEvents.CHAIN_PLACE, 1.0F, 1.2F);
                    discard();
                    return;
                }
                setDeltaMovement(back.normalize().scale(1.8));
                hasImpulse = true;
                setPos(position().add(getDeltaMovement()));
            }
        }
    }

    private void pull(ButcherEntity butcher) {
        if (hooked == null || !hooked.isAlive() || hooked.isSpectator() || hooked.level() != level()) {
            setPhase(RETURNING);
            return;
        }
        Vec3 to = butcher.position().subtract(hooked.position());
        if (to.length() <= 2.8 || phaseTicks > 60) {
            hooked.setDeltaMovement(Vec3.ZERO);
            hooked.hurtMarked = true;
            setPhase(RETURNING);
            return;
        }
        Vec3 v = to.normalize().scale(0.8);
        hooked.setDeltaMovement(v.x, v.y + 0.12, v.z);
        hooked.hurtMarked = true;
        hooked.fallDistance = 0;
        setPos(hooked.getX(), hooked.getY(0.6), hooked.getZ());
        if (phaseTicks % 4 == 0) playSound(SoundEvents.CHAIN_STEP, 1.2F, 0.8F);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity instanceof LivingEntity && entity != getOwner() && super.canHitEntity(entity)
                && !(entity instanceof Player p && p.isCreative());
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (result.getEntity() instanceof LivingEntity living) {
            hooked = living;
            living.stopRiding();
            setPhase(HOOKED);
            playSound(SoundEvents.TRIDENT_HIT, 1.5F, 0.7F);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        playSound(SoundEvents.TRIDENT_HIT_GROUND, 1.5F, 0.6F);
        setPos(result.getLocation());
        setPhase(STUCK);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
