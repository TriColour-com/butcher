package com.example.butchermod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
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

/** Flying pencil guardian. It circles a living owner, takes hits for that owner and throws chalk at hostiles. */
public class SmallPenangEntity extends PathfinderMob {
    public static final int MAX_COMPANIONS = 3;
    private static final int CHALK_COOLDOWN = 48;
    private static final int CHALK_WINDUP_TICKS = 7;
    private static final int CHALK_ANIMATION_TICKS = 18;
    private static final double ORBIT_ANGULAR_SPEED = 0.022;
    private static final float AIM_TURN_SPEED = 11.0F;
    private static final float AIM_READY_ANGLE = 22.0F;
    private static final int NO_ATTACK_TICK = -10000;
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(SmallPenangEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ORBIT_SLOT =
            SynchedEntityData.defineId(SmallPenangEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CHALK_ATTACK_TICK =
            SynchedEntityData.defineId(SmallPenangEntity.class, EntityDataSerializers.INT);

    @Nullable private UUID ownerUUID;
    private int chalkCooldown = 18;
    private int chalkWindupTicks;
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
        entityData.define(CHALK_ATTACK_TICK, NO_ATTACK_TICK);
    }

    /** Assigns a player or the large Penang as this guardian's protected owner. */
    public void setDefenderOwner(LivingEntity owner, int slot) {
        ownerUUID = owner.getUUID();
        entityData.set(OWNER_ID, owner.getId());
        entityData.set(ORBIT_SLOT, Math.floorMod(slot, MAX_COMPANIONS));
        setPos(owner.getX(), owner.getY() + orbitHeight(owner), owner.getZ());
    }

    public boolean isOwnedBy(Entity owner) {
        if (owner == null) return false;
        return ownerUUID != null ? ownerUUID.equals(owner.getUUID()) : entityData.get(OWNER_ID) == owner.getId();
    }

    public int getOrbitSlot() {
        return entityData.get(ORBIT_SLOT);
    }

    /** Texture index into the nine-expression pencil face atlas. */
    public int getMoodIndex() {
        if (hurtTime > 0) return 8;

        // CHALK_ATTACK_TICK is synchronized, so the face changes on both client and server
        // in step with the wind-up/release/recovery animation.
        int start = entityData.get(CHALK_ATTACK_TICK);
        if (start != NO_ATTACK_TICK) {
            float elapsed = Math.max(0.0F, tickCount - start);
            float progress = elapsed / CHALK_ANIMATION_TICKS;
            if (progress < 0.38F) return 0; // focused wind-up
            if (progress < 0.68F) return 3; // release
            return 5;                       // follow-through and recovery
        }

        // A quiet idle expression alternates occasionally rather than flickering every tick.
        return (tickCount / 100) % 2 == 0 ? 1 : 2;
    }

    /** Returns 0..1 for the complete wind-up, release, follow-through and recovery. */
    public float getChalkAttackProgress(float ageInTicks) {
        int start = entityData.get(CHALK_ATTACK_TICK);
        if (start == NO_ATTACK_TICK) return 1.0F;
        float elapsed = ageInTicks - start;
        if (elapsed < 0.0F) return 1.0F;
        return Mth.clamp(elapsed / CHALK_ANIMATION_TICKS, 0.0F, 1.0F);
    }

    @Nullable
    public LivingEntity getDefendedEntity() {
        int id = entityData.get(OWNER_ID);
        Entity byId = id < 0 ? null : level().getEntity(id);
        if (byId instanceof LivingEntity living
                && (level().isClientSide || ownerUUID == null || ownerUUID.equals(living.getUUID()))) {
            return living;
        }

        if (!level().isClientSide && ownerUUID != null && level() instanceof ServerLevel serverLevel) {
            Entity byUuid = serverLevel.getEntity(ownerUUID);
            if (byUuid instanceof LivingEntity living) {
                entityData.set(OWNER_ID, living.getId());
                return living;
            }
        }
        return null;
    }

    @Nullable
    public Player getDefendedPlayer() {
        LivingEntity owner = getDefendedEntity();
        return owner instanceof Player player ? player : null;
    }

    /** Used by item and boss logic to find already summoned companions. */
    public static int countOwned(Level level, LivingEntity owner) {
        return level.getEntitiesOfClass(SmallPenangEntity.class, owner.getBoundingBox().inflate(64.0),
                defender -> defender.isAlive() && defender.isOwnedBy(owner)).size();
    }

    /** Summons until the owner has desiredTotal living guardians; returns the number created. */
    public static int summonForOwner(LivingEntity owner, int desiredTotal) {
        Level level = owner.level();
        if (level.isClientSide || owner.isRemoved() || !owner.isAlive()) return 0;
        int targetCount = Mth.clamp(desiredTotal, 0, MAX_COMPANIONS);
        java.util.List<SmallPenangEntity> active = level.getEntitiesOfClass(SmallPenangEntity.class,
                owner.getBoundingBox().inflate(64.0), defender -> defender.isAlive() && defender.isOwnedBy(owner));
        if (active.size() >= targetCount) return 0;

        boolean[] usedSlots = new boolean[MAX_COMPANIONS];
        for (SmallPenangEntity defender : active) usedSlots[defender.getOrbitSlot()] = true;
        int created = 0;
        for (int slot = 0; slot < MAX_COMPANIONS && active.size() + created < targetCount; slot++) {
            if (usedSlots[slot]) continue;
            SmallPenangEntity defender = ButcherMod.SMALL_PENANG.get().create(level);
            if (defender == null) break;
            defender.setDefenderOwner(owner, slot);
            defender.moveTo(owner.getX(), owner.getY() + orbitHeight(owner), owner.getZ(), owner.getYRot(), 0.0F);
            if (level.addFreshEntity(defender)) created++;
        }

        if (created > 0) {
            SoundSource source = owner instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE;
            level.playSound(null, owner.blockPosition(), ButcherSounds.PENCIL_SUMMON.get(), source,
                    1.45F, 0.94F + owner.getRandom().nextFloat() * 0.12F);
            if (level instanceof ServerLevel server) {
                server.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,
                        owner.getX(), owner.getY() + owner.getBbHeight() * 0.58, owner.getZ(),
                        12 * created, 0.75, 0.65, 0.75, 0.035);
            }
        }
        return created;
    }

    private static double orbitHeight(LivingEntity owner) {
        return Mth.clamp(owner.getBbHeight() * 0.62, 1.15, 1.78);
    }

    private static double orbitRadius(LivingEntity owner) {
        return Math.max(1.25, owner.getBbWidth() * 0.90 + 0.35);
    }

    @Override
    public void tick() {
        super.tick();
        updateSwingTime();
        setNoGravity(true);
        noPhysics = true;
        if (level().isClientSide) return;

        LivingEntity owner = getDefendedEntity();
        if (owner == null || !owner.isAlive() || owner.isRemoved()) {
            if (++ownerMissingTicks > 100) discard();
            return;
        }
        ownerMissingTicks = 0;
        if (entityData.get(OWNER_ID) != owner.getId()) entityData.set(OWNER_ID, owner.getId());

        // A slightly elliptical orbit reads as flight rather than a rigid carousel.
        double slotPhase = entityData.get(ORBIT_SLOT) * (Math.PI * 2.0 / MAX_COMPANIONS);
        double angle = tickCount * ORBIT_ANGULAR_SPEED + slotPhase;
        double radius = orbitRadius(owner);
        double bob = Math.sin(tickCount * 0.075 + slotPhase * 1.35) * 0.085;
        Vec3 desired = new Vec3(
                owner.getX() + Math.cos(angle) * radius,
                owner.getY() + orbitHeight(owner) + bob,
                owner.getZ() + Math.sin(angle) * radius * 0.92);

        // Ease toward the moving orbit point instead of snapping every server tick.
        // A larger correction is used only when the owner teleports or gets far away.
        Vec3 offset = desired.subtract(position());
        if (offset.lengthSqr() > 25.0) {
            setPos(desired.x, desired.y, desired.z);
        } else {
            setPos(getX() + offset.x * 0.38,
                    getY() + offset.y * 0.38,
                    getZ() + offset.z * 0.38);
        }
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;

        // For x=cos(angle), z=sin(angle), this is the actual tangent heading.
        // The old extra +90 degrees made the tiny pencils face sideways while orbiting.
        float tangentYaw = (float) (angle * 180.0 / Math.PI);
        tickChalkAttack(owner, tangentYaw);
    }

    private void tickChalkAttack(LivingEntity owner, float tangentYaw) {
        if (chalkCooldown > 0) chalkCooldown--;

        LivingEntity nearest = level().getEntitiesOfClass(LivingEntity.class,
                        getBoundingBox().inflate(13.0), candidate -> isChalkTarget(candidate, owner)
                        && hasLineOfSight(candidate))
                .stream()
                .min(Comparator.comparingDouble(this::distanceToSqr))
                .orElse(null);

        // Keep a valid target briefly rather than snapping between two nearby mobs.
        LivingEntity current = getTarget();
        LivingEntity target = nearest;
        if (isChalkTarget(current, owner) && hasLineOfSight(current)
                && distanceToSqr(current) <= 13.0 * 13.0
                && (nearest == null || distanceToSqr(current) <= distanceToSqr(nearest) * 1.18)) {
            target = current;
        }
        if (getTarget() != target) setTarget(target);

        if (target == null || !target.isAlive() || !hasLineOfSight(target)) {
            if (chalkWindupTicks > 0) {
                chalkWindupTicks = 0;
                entityData.set(CHALK_ATTACK_TICK, NO_ATTACK_TICK);
            }
            // Smoothly return to the orbit direction; do not reset yaw before each aim update.
            float idleYaw = Mth.approachDegrees(getYRot(), tangentYaw, 7.0F);
            setYRot(idleYaw);
            yBodyRot = idleYaw;
            yHeadRot = idleYaw;
            return;
        }

        float wantedYaw = (float) (Math.atan2(target.getZ() - getZ(), target.getX() - getX())
                * 180.0 / Math.PI) - 90.0F;
        float aimedYaw = Mth.approachDegrees(getYRot(), wantedYaw, AIM_TURN_SPEED);
        setYRot(aimedYaw);
        yBodyRot = aimedYaw;
        yHeadRot = aimedYaw;

        float remainingTurn = Math.abs(Mth.wrapDegrees(wantedYaw - aimedYaw));
        if (chalkWindupTicks > 0) {
            // Cancel the throw if the target suddenly crosses behind the pencil.
            if (remainingTurn > 55.0F) {
                chalkWindupTicks = 0;
                entityData.set(CHALK_ATTACK_TICK, NO_ATTACK_TICK);
            } else if (--chalkWindupTicks == 0) {
                launchChalk(target);
            }
            return;
        }
        if (chalkCooldown > 0 || remainingTurn > AIM_READY_ANGLE) return;

        // Begin the throw only after the body has actually turned toward its target.
        chalkWindupTicks = CHALK_WINDUP_TICKS;
        entityData.set(CHALK_ATTACK_TICK, tickCount);
    }

    private void launchChalk(LivingEntity target) {
        if (target == null || !target.isAlive() || !hasLineOfSight(target)) {
            entityData.set(CHALK_ATTACK_TICK, NO_ATTACK_TICK);
            return;
        }
        ChalkProjectile chalk = new ChalkProjectile(ButcherMod.CHALK_PROJECTILE.get(), level());
        chalk.setOwner(this);

        // Spawn the chalk from the animated left hand, ahead of the tiny body.
        double yaw = Math.toRadians(getYRot());
        Vec3 forward = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
        Vec3 left = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
        Vec3 hand = position().add(forward.scale(0.22)).add(left.scale(0.095)).add(0.0, 0.34, 0.0);
        chalk.setPos(hand.x, hand.y, hand.z);

        Vec3 aim = target.getBoundingBox().getCenter().subtract(chalk.position());
        chalk.shoot(aim.x, aim.y, aim.z, 1.42F, 0.45F);
        if (level().addFreshEntity(chalk)) {
            playSound(ButcherSounds.PENCIL_CHALK_THROW.get(), 1.15F,
                    0.96F + random.nextFloat() * 0.12F);
        }
        // Always apply cooldown, including failed entity insertion, to prevent rapid re-throws.
        chalkCooldown = CHALK_COOLDOWN;
    }

    /** Only hostile mobs are valid: never players, allies, pencil entities or the owner. */
    public static boolean isChalkTarget(LivingEntity candidate, @Nullable LivingEntity owner) {
        if (candidate == null || !candidate.isAlive() || candidate.isSpectator() || candidate == owner) return false;
        if (candidate instanceof Player || candidate instanceof SmallPenangEntity
                || candidate instanceof PenangEntity || candidate instanceof ButcherEntity) return false;
        if (candidate instanceof Enemy) return true;
        return owner != null && candidate instanceof Mob mob
                && (mob.getTarget() == owner || mob.getLastHurtByMob() == owner);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ButcherSounds.PENCIL_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 115;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ButcherSounds.PENCIL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ButcherSounds.PENCIL_BREAK.get();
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
        // Orbit and chalk targeting are controlled explicitly in tick().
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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerUUID != null) tag.putUUID("DefenderOwner", ownerUUID);
        tag.putInt("OrbitSlot", entityData.get(ORBIT_SLOT));
        tag.putInt("ChalkCooldown", chalkCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("DefenderOwner")) ownerUUID = tag.getUUID("DefenderOwner");
        entityData.set(ORBIT_SLOT, Math.floorMod(tag.getInt("OrbitSlot"), MAX_COMPANIONS));
        chalkCooldown = tag.getInt("ChalkCooldown");
    }
}
