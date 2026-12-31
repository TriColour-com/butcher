package com.example.butchermod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.UUID;

/** A tiny flying pencil companion that circles its owner and throws chalk at threats. */
public class SmallPenangEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(SmallPenangEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ORBIT_SLOT =
            SynchedEntityData.defineId(SmallPenangEntity.class, EntityDataSerializers.INT);

    private static final double ORBIT_RADIUS = 1.25;
    private static final int MAX_COMPANIONS = 3;
    private static final int CHALK_COOLDOWN = 38;

    @Nullable private UUID ownerUUID;
    private int chalkCooldown = 18;
    private int ownerMissingTicks;

    public SmallPenangEntity(EntityType<? extends SmallPenangEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setNoGravity(true);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(OWNER_ID, -1);
        entityData.define(ORBIT_SLOT, 0);
    }

    public void setDefenderOwner(Player owner, int slot) {
        ownerUUID = owner.getUUID();
        entityData.set(OWNER_ID, owner.getId());
        entityData.set(ORBIT_SLOT, Math.floorMod(slot, MAX_COMPANIONS));
        setPos(owner.getX(), owner.getY() + 1.2, owner.getZ());
    }

    public boolean isOwnedBy(Player player) {
        return ownerUUID != null ? ownerUUID.equals(player.getUUID()) : entityData.get(OWNER_ID) == player.getId();
    }

    public int getOrbitSlot() {
        return entityData.get(ORBIT_SLOT);
    }

    @Nullable
    public Player getDefendedPlayer() {
        int id = entityData.get(OWNER_ID);
        Entity byId = id < 0 ? null : level().getEntity(id);
        if (byId instanceof Player player) return player;

        if (!level().isClientSide && ownerUUID != null && level() instanceof ServerLevel serverLevel) {
            return serverLevel.getServer().getPlayerList().getPlayer(ownerUUID);
        }
        return null;
    }

    /** Texture index into the nine-expression face atlas. */
    public int getMoodIndex() {
        if (hurtTime > 0) return 8;
        if (getTarget() != null) return 0;
        return (tickCount / 90) % 2 == 0 ? 1 : 2;
    }

    @Override
    public void tick() {
        super.tick();
        updateSwingTime();
        setNoGravity(true);
        noPhysics = true;

        if (level().isClientSide) return;

        Player owner = getDefendedPlayer();
        if (owner == null || !owner.isAlive() || owner.isRemoved()) {
            if (++ownerMissingTicks > 100) discard();
            return;
        }
        ownerMissingTicks = 0;
        if (entityData.get(OWNER_ID) != owner.getId()) entityData.set(OWNER_ID, owner.getId());

        // Each defender has its own orbit slot; all of them keep a steady distance from the player.
        double angle = tickCount * 0.075 + entityData.get(ORBIT_SLOT) * (Math.PI * 2.0 / MAX_COMPANIONS);
        double bob = Math.sin(tickCount * 0.16 + entityData.get(ORBIT_SLOT)) * 0.16;
        double x = owner.getX() + Math.cos(angle) * ORBIT_RADIUS;
        double y = owner.getY() + 1.25 + bob;
        double z = owner.getZ() + Math.sin(angle) * ORBIT_RADIUS;
        setPos(x, y, z);
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;

        float tangentYaw = (float) (angle * 180.0 / Math.PI);
        setYRot(tangentYaw);
        yRotO = tangentYaw;
        yBodyRot = tangentYaw;
        yHeadRot = tangentYaw;

        tickChalkAttack(owner);
    }

    private void tickChalkAttack(Player owner) {
        if (chalkCooldown > 0) chalkCooldown--;

        LivingEntity target = level().getEntitiesOfClass(LivingEntity.class,
                        getBoundingBox().inflate(13.0), candidate -> isThreat(candidate, owner))
                .stream()
                .min(Comparator.<LivingEntity>comparingDouble(candidate -> distanceToSqr(candidate)))
                .orElse(null);
        setTarget(target);
        if (target == null || chalkCooldown > 0 || !hasLineOfSight(target)) return;

        ChalkProjectile chalk = new ChalkProjectile(ButcherMod.CHALK_PROJECTILE.get(), level());
        chalk.setOwner(this);
        chalk.setPos(getX(), getY() + 0.15, getZ());
        Vec3 aim = target.getBoundingBox().getCenter().subtract(chalk.position());
        chalk.shoot(aim.x, aim.y, aim.z, 1.25F, 2.0F);
        level().addFreshEntity(chalk);
        playSound(SoundEvents.SNOWBALL_THROW, 0.8F, 1.2F + random.nextFloat() * 0.2F);
        chalkCooldown = CHALK_COOLDOWN;
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    private boolean isThreat(LivingEntity candidate, Player owner) {
        if (candidate == this || candidate == owner || !candidate.isAlive() || candidate.isSpectator()) return false;
        if (candidate instanceof Player) return false;
        if (candidate instanceof SmallPenangEntity || candidate instanceof PenangEntity || candidate instanceof ButcherEntity) return false;
        if (candidate instanceof Enemy) return true;
        return candidate instanceof Mob mob && (mob.getTarget() == owner || mob.getLastHurtByMob() == owner);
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

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.FOLLOW_RANGE, 16.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        // Movement and targeting are controlled by the owner-orbit/throw logic in tick().
    }

    @Override
    public void travel(Vec3 input) {
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerUUID != null) tag.putUUID("DefenderOwner", ownerUUID);
        tag.putInt("OrbitSlot", entityData.get(ORBIT_SLOT));
        tag.putInt("ChalkCooldown", chalkCooldown);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("DefenderOwner")) ownerUUID = tag.getUUID("DefenderOwner");
        entityData.set(ORBIT_SLOT, Math.floorMod(tag.getInt("OrbitSlot"), MAX_COMPANIONS));
        chalkCooldown = tag.getInt("ChalkCooldown");
    }
}
