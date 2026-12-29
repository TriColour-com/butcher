package com.example.butchermod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

public class ButcherEntity extends Monster {
    public static final int IDLE = 0, AIMING = 1, SLASHING = 2, CHOPPING = 3, THROWN = 4, REELING = 5;
    private static final int CHOP_IMPACT = 10, CHOP_END = 18;

    /** Client side: tickCount when the current animation began. */
    public int animationStart;
    private int chopTicks;

    private static final EntityDataAccessor<Integer> STATE =
            SynchedEntityData.defineId(ButcherEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HARPOON_OUT =
            SynchedEntityData.defineId(ButcherEntity.class, EntityDataSerializers.BOOLEAN);

    private int harpoonCooldown;
    private int slashCooldown;
    @Nullable
    private HarpoonEntity harpoon;

    public ButcherEntity(EntityType<? extends ButcherEntity> type, Level level) {
        super(type, level);
        this.xpReward = 30;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.FOLLOW_RANGE, 32.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData data,
                                        @Nullable CompoundTag tag) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(ButcherConfig.HEALTH.get());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(ButcherConfig.CLEAVER_DAMAGE.get());
        setHealth(getMaxHealth());
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SlashGoal());
        goalSelector.addGoal(2, new HarpoonGoal());
        goalSelector.addGoal(3, new CleaverGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STATE, IDLE);
        entityData.define(HARPOON_OUT, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) animationStart = tickCount;
    }

    private void tickChop() {
        if (getState() != CHOPPING) return;
        chopTicks++;
        LivingEntity target = getTarget();
        if (chopTicks == CHOP_IMPACT) {
            playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.7F);
            if (target != null && target.isAlive() && distanceTo(target) <= 3.2F && hasLineOfSight(target)) {
                doHurtTarget(target);
                ((ServerLevel) level()).sendParticles(ParticleTypes.SWEEP_ATTACK,
                        target.getX(), target.getY(0.6), target.getZ(), 1, 0, 0, 0, 0);
            }
        }
        if (chopTicks >= CHOP_END) entityData.set(STATE, IDLE);
    }

    public int getState() {
        return entityData.get(STATE);
    }

    public boolean isHarpoonOut() {
        return entityData.get(HARPOON_OUT);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide) {
            if (harpoonCooldown > 0) harpoonCooldown--;
            if (slashCooldown > 0) slashCooldown--;
            tickChop();
            if (harpoon != null && harpoon.isRemoved()) harpoon = null;
            entityData.set(HARPOON_OUT, harpoon != null);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("HarpoonCooldown", harpoonCooldown);
        tag.putInt("SlashCooldown", slashCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        harpoonCooldown = tag.getInt("HarpoonCooldown");
        slashCooldown = tag.getInt("SlashCooldown");
    }

    private static boolean validVictim(@Nullable LivingEntity e) {
        return e instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PIGLIN_BRUTE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PIGLIN_BRUTE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PIGLIN_BRUTE_DEATH;
    }

    /** Chases like a normal melee mob, but winds up each cleaver strike before it lands. */
    private class CleaverGoal extends MeleeAttackGoal {
        CleaverGoal() {
            super(ButcherEntity.this, 1.0, false);
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity enemy, double distSqr) {
            if (distSqr <= getAttackReachSqr(enemy) && isTimeToAttack() && getState() == IDLE) {
                resetAttackCooldown();
                chopTicks = 0;
                entityData.set(STATE, CHOPPING);
            }
        }
    }

    private class HarpoonGoal extends Goal {
        private static final int WINDUP = 20;
        private int ticks;

        HarpoonGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (harpoonCooldown > 0 || harpoon != null || !validVictim(target)) return false;
            double d = distanceTo(target);
            return d > 5.0 && d <= ButcherConfig.HARPOON_RANGE.get() && hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            if (ticks < WINDUP) return validVictim(getTarget());
            return harpoon != null && !harpoon.isRemoved();
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            entityData.set(STATE, AIMING);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target != null) {
                getLookControl().setLookAt(target, 30.0F, 30.0F);
                if (ticks < WINDUP) {
                    setYRot((float) (Math.atan2(target.getZ() - getZ(), target.getX() - getX())
                            * 180.0 / Math.PI) - 90.0F);
                    yBodyRot = getYRot();
                }
            }
            if (++ticks == WINDUP && target != null) {
                HarpoonEntity h = new HarpoonEntity(ButcherMod.HARPOON.get(), level());
                h.setOwner(ButcherEntity.this);
                h.setPos(HarpoonEntity.hand(position(), yBodyRot * ((float) Math.PI / 180F)));
                Vec3 aim = target.getBoundingBox().getCenter().subtract(h.position());
                h.shoot(aim.x, aim.y, aim.z, 1.6F, 0.5F);
                level().addFreshEntity(h);
                harpoon = h;
                harpoonCooldown = ButcherConfig.HARPOON_COOLDOWN.get() * 20;
                entityData.set(HARPOON_OUT, true);
                playSound(SoundEvents.TRIDENT_THROW, 1.5F, 0.7F);
                entityData.set(STATE, THROWN);
            }
            if (harpoon != null && harpoon.getPhase() == HarpoonEntity.HOOKED && getState() != REELING) {
                entityData.set(STATE, REELING);
            } else if (harpoon != null && harpoon.getPhase() == HarpoonEntity.RETURNING && getState() == REELING) {
                entityData.set(STATE, THROWN);
            }
        }

        @Override
        public void stop() {
            entityData.set(STATE, IDLE);
        }
    }

    private class SlashGoal extends Goal {
        private static final int DURATION = 100; // 5 seconds
        private static final int HITS = 4;
        private LivingEntity victim;
        private int ticks;

        SlashGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return slashCooldown == 0 && harpoon == null && validVictim(target)
                    && distanceTo(target) <= 3.0F && hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < DURATION && validVictim(victim) && victim.level() == level()
                    && distanceTo(victim) < 6.0F;
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            victim = getTarget();
            ticks = 0;
            getNavigation().stop();
            entityData.set(STATE, SLASHING);
            victim.stopRiding();
            victim.setDeltaMovement(Vec3.ZERO);
            victim.hurtMarked = true;
            pin();
        }

        private void pin() {
            victim.addEffect(new MobEffectInstance(ButcherMod.PINNED.get(), 10, 0, false, false, true));
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(victim, 30.0F, 30.0F);
            ticks++;
            if (ticks % 5 == 0) pin();
            if (ticks % (DURATION / HITS) == 0) {
                playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.6F);
                ((ServerLevel) level()).sendParticles(ParticleTypes.SWEEP_ATTACK,
                        victim.getX(), victim.getY(0.6), victim.getZ(), 2, 0.3, 0.2, 0.3, 0.0);
                ((ServerLevel) level()).sendParticles(ParticleTypes.DAMAGE_INDICATOR,
                        victim.getX(), victim.getY(0.6), victim.getZ(), 6, 0.3, 0.3, 0.3, 0.1);
            }
            if (ticks % (DURATION / HITS) == 0) {
                DamageSource source = new DamageSource(level().registryAccess()
                        .registryOrThrow(Registries.DAMAGE_TYPE)
                        .getHolderOrThrow(ButcherMod.SLASH_DAMAGE), ButcherEntity.this);
                victim.invulnerableTime = 0;
                victim.hurt(source, (float) (ButcherConfig.SLASH_DAMAGE.get() / HITS));
            }
        }

        @Override
        public void stop() {
            if (victim != null) victim.removeEffect(ButcherMod.PINNED.get());
            victim = null;
            slashCooldown = ButcherConfig.SLASH_COOLDOWN.get() * 20;
            entityData.set(STATE, IDLE);
        }
    }
}
