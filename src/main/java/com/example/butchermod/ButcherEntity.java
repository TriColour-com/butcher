package com.example.butchermod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.Comparator;

public class ButcherEntity extends Monster {
    public static final int IDLE = 0, AIMING = 1, SLASHING = 2, CHOPPING = 3, THROWN = 4, REELING = 5, EATING = 6, PUSHING = 7;
    private static final int MEAL_TICKS = 30;

    @Nullable
    private Mob meal;
    private int mealTicks;
    /** A mob he could not reach; skipped for a while. */
    @Nullable
    private Mob unreachable;
    private int forgetUnreachable;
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
        if (usesRetreatGoal()) goalSelector.addGoal(1, new RetreatGoal());
        if (usesFeedGoal()) goalSelector.addGoal(2, new FeedGoal());
        goalSelector.addGoal(3, new SlashGoal());
        goalSelector.addGoal(4, new HarpoonGoal());
        goalSelector.addGoal(5, new CleaverGoal());
        if (usesRandomStrollGoal()) goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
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
            playSound(getActionImpactSound(), 1.0F, 0.7F);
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
            if (isLow()) {
                harpoonCooldown = Math.min(harpoonCooldown, ButcherConfig.LOW_HARPOON_COOLDOWN.get() * 20);
            }
            tickChop();
            tickMeal();
            if (forgetUnreachable > 0 && --forgetUnreachable == 0) unreachable = null;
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

    protected SoundEvent getHarpoonLaunchSound() {
        return SoundEvents.TRIDENT_THROW;
    }

    protected SoundEvent getActionImpactSound() {
        return SoundEvents.PLAYER_ATTACK_SWEEP;
    }

    protected SoundEvent getPushImpactSound() {
        return SoundEvents.PLAYER_ATTACK_KNOCKBACK;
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

    /** Where the thrown hook or band starts and returns to. */
    public Vec3 handPosition(Vec3 feet, float yaw) {
        return HarpoonEntity.hand(feet, yaw);
    }

    protected boolean isLow() {
        return getHealth() <= getMaxHealth() * ButcherConfig.LOW_HEALTH_PERCENT.get() / 100.0F;
    }

    /** Subclasses can replace the Butcher's low-health feeding mechanic. */
    protected boolean canEatMobs() {
        return true;
    }

    /** Whether the low-health push/retreat sequence should run. */
    protected boolean usesLowHealthRetreat() {
        return true;
    }

    /** By default the Butcher saves its harpoon for normal health. */
    protected boolean canUseHarpoonAtLowHealth() {
        return false;
    }

    /** Goal switches let variants remove unrelated behavior without inheriting conflicting AI. */
    protected boolean usesRetreatGoal() {
        return true;
    }

    protected boolean usesFeedGoal() {
        return true;
    }

    protected boolean usesRandomStrollGoal() {
        return true;
    }

    // While carving someone up he can neither shove them nor be shoved.
    @Override
    protected void doPush(Entity other) {
        if (other instanceof LivingEntity living && living.hasEffect(ButcherMod.PINNED.get())) return;
        super.doPush(other);
    }

    @Override
    public boolean isPushable() {
        return getState() != SLASHING && super.isPushable();
    }

    /** A mob he may eat: under 10 hearts, not named, not somebody's tamed pet. */
    private boolean edible(Mob m) {
        return canEatMobs() && m != this && !(m instanceof ButcherEntity)
                && !(m instanceof SmallPenangEntity) && !(m instanceof AbstractVillager)
                && m.isAlive() && m.getHealth() < 20.0F
                && !m.hasCustomName() && !(m instanceof TamableAnimal pet && pet.isTame());
    }

    /** Animals first, then the nearest. */
    @Nullable
    private Mob findPrey(double range, boolean needSight) {
        if (!canEatMobs()) return null;
        return level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(range),
                        m -> edible(m) && m != unreachable && distanceTo(m) <= range
                                && (!needSight || hasLineOfSight(m)))
                .stream()
                .min(Comparator.<Mob>comparingInt(m -> m instanceof Animal ? 0 : 1)
                        .thenComparingDouble(m -> distanceToSqr(m)))
                .orElse(null);
    }

    /** Called when a mob has been dragged within reach. */
    public void startMeal(Mob mob) {
        if (!canEatMobs() || mob == null || !mob.isAlive()) return;
        meal = mob;
        mealTicks = 0;
        entityData.set(STATE, EATING);
    }

    private void finishMeal() {
        if (meal.isAlive()) meal.discard(); // swallowed whole, no drops
        meal = null;
        heal(ButcherConfig.MEAL_HEAL.get());
        ((ServerLevel) level()).sendParticles(ParticleTypes.HEART,
                getX(), getY() + 2.8, getZ(), 8, 0.6, 0.3, 0.6, 0.0);
        playSound(SoundEvents.PLAYER_BURP, 1.5F, 0.5F);
        entityData.set(STATE, IDLE);
    }

    private void tickMeal() {
        if (meal == null || !isAlive()) return;
        if (!meal.isAlive()) {
            finishMeal();
            return;
        }
        mealTicks++;
        Vec3 front = Vec3.directionFromRotation(0, yBodyRot);
        meal.setPos(getX() + front.x * 1.2, getY() + 1.2, getZ() + front.z * 1.2);
        meal.setDeltaMovement(Vec3.ZERO);
        meal.fallDistance = 0;
        if (mealTicks % 6 == 0) {
            playSound(SoundEvents.GENERIC_EAT, 1.5F, 0.6F);
            ((ServerLevel) level()).sendParticles(
                    new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BEEF)),
                    meal.getX(), meal.getY(0.5), meal.getZ(), 10, 0.25, 0.25, 0.25, 0.08);
        }
        if (mealTicks >= MEAL_TICKS) finishMeal();
    }

    private HarpoonEntity throwHarpoon(Vec3 at, int mode, @Nullable Entity intended) {
        HarpoonEntity h = new HarpoonEntity(ButcherMod.HARPOON.get(), level());
        h.setOwner(this);
        h.setMode(mode, intended);
        h.setPos(handPosition(position(), yBodyRot * ((float) Math.PI / 180F)));
        Vec3 aim = at.subtract(h.position());
        h.shoot(aim.x, aim.y, aim.z, 1.6F, 0.0F);
        level().addFreshEntity(h);
        harpoon = h;
        entityData.set(HARPOON_OUT, true);
        entityData.set(STATE, THROWN);
        playSound(getHarpoonLaunchSound(), 1.5F, 0.7F);
        return h;
    }

    private void face(Vec3 at) {
        setYRot((float) (Math.atan2(at.z - getZ(), at.x - getX()) * 180.0 / Math.PI) - 90.0F);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    /** A spot away from the threat where the harpoon can dig in. */
    private Vec3 escapePoint(LivingEntity threat) {
        Vec3 away = position().subtract(threat.position()).multiply(1, 0, 1).normalize();
        Vec3 from = position().add(0, 1.85, 0);
        for (int degrees : new int[]{0, 35, -35, 70, -70, 110, -110}) {
            Vec3 to = position().add(away.yRot(degrees * (float) Math.PI / 180F).scale(14)).add(0, -0.5, 0);
            HitResult hit = level().clip(new ClipContext(from, to,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(from) >= 6) return to;
        }
        return position().add(away.scale(14)).add(0, -0.5, 0);
    }

    /** Low health: shove the player, then hook a meal, or harpoon away if there is none. */
    private class RetreatGoal extends Goal {
        private static final int PUSH_TICKS = 10, FIRE_TICK = 30;
        private int ticks;
        private boolean finished;
        private boolean ate;
        @Nullable
        private Mob prey;
        @Nullable
        private Vec3 escape;

        RetreatGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!usesLowHealthRetreat() || !isLow() || harpoonCooldown > 0 || harpoon != null || meal != null) return false;
            if (findPrey(ButcherConfig.HARPOON_RANGE.get() - 1, true) != null) return true;
            LivingEntity target = getTarget();
            return validVictim(target) && (distanceTo(target) <= 5.0F || findPrey(48, false) == null);
        }

        @Override
        public boolean canContinueToUse() {
            return !finished;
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
            finished = false;
            ate = false;
            prey = null;
            escape = null;
            getNavigation().stop();
            harpoonCooldown = ButcherConfig.LOW_HARPOON_COOLDOWN.get() * 20;
            LivingEntity target = getTarget();
            if (validVictim(target) && distanceTo(target) <= 5.0F) {
                face(target.position());
                entityData.set(STATE, PUSHING);
                Vec3 away = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                target.stopRiding();
                target.setDeltaMovement(away.x * 1.6, 0.55, away.z * 1.6);
                target.hurtMarked = true;
                if (ButcherConfig.PUSH_SLOW_SECONDS.get() > 0) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                            ButcherConfig.PUSH_SLOW_SECONDS.get() * 20, 1), ButcherEntity.this);
                }
                playSound(getPushImpactSound(), 1.5F, 0.6F);
            } else {
                ticks = PUSH_TICKS - 1;
            }
        }

        @Override
        public void tick() {
            if (meal != null) {
                ate = true;
                return;
            }
            if (ate) {
                finished = true;
                return;
            }
            ticks++;
            if (ticks < PUSH_TICKS) return;
            if (ticks == PUSH_TICKS) {
                prey = findPrey(ButcherConfig.HARPOON_RANGE.get() - 1, true);
                if (prey != null && distanceTo(prey) <= 3.2F) {
                    startMeal(prey); // already in reach
                    return;
                }
                if (prey == null) {
                    LivingEntity target = getTarget();
                    // food exists but is out of sight: FeedGoal walks to it instead
                    if (!validVictim(target) || findPrey(48, false) != null) {
                        finished = true;
                        return;
                    }
                    escape = escapePoint(target);
                }
                entityData.set(STATE, AIMING);
            }
            if (ticks < FIRE_TICK) {
                if (prey != null) face(prey.position());
                else if (escape != null) face(escape);
                return;
            }
            if (ticks == FIRE_TICK) {
                if (prey != null && prey.isAlive()) {
                    throwHarpoon(prey.getBoundingBox().getCenter(), HarpoonEntity.HOOK_PREY, prey);
                } else if (escape != null) {
                    throwHarpoon(escape, HarpoonEntity.ESCAPE, null);
                } else {
                    finished = true;
                }
                return;
            }
            if (harpoon == null || harpoon.isRemoved()) {
                finished = true;
                return;
            }
            int phase = harpoon.getPhase();
            entityData.set(STATE, phase == HarpoonEntity.HOOKED || phase == HarpoonEntity.ANCHORED
                    ? REELING : THROWN);
        }

        @Override
        public void stop() {
            if (meal == null) entityData.set(STATE, IDLE);
        }
    }

    /** Low health: go to food and eat it before doing any more fighting. */
    private class FeedGoal extends Goal {
        @Nullable
        private Mob food;
        private int ticks;

        FeedGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!canEatMobs() || !isLow() || harpoon != null) return false;
            food = findPrey(48, false);
            return food != null;
        }

        @Override
        public boolean canContinueToUse() {
            return canEatMobs() && (meal != null || (isLow() && food != null && edible(food) && ticks < 200
                    && distanceTo(food) <= 56));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            if (meal != null || food == null) return;
            getLookControl().setLookAt(food, 30.0F, 30.0F);
            if (distanceTo(food) <= 3.2F && hasLineOfSight(food)) {
                getNavigation().stop();
                startMeal(food);
                return;
            }
            if (ticks++ % 10 == 0) getNavigation().moveTo(food, 1.35);
        }

        @Override
        public void stop() {
            if (ticks >= 200) {
                unreachable = food;
                forgetUnreachable = 600;
            }
            food = null;
            getNavigation().stop();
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
            if ((isLow() && !canUseHarpoonAtLowHealth()) || harpoonCooldown > 0 || harpoon != null || !validVictim(target)) return false;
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
                    float wantedYaw = (float) (Math.atan2(target.getZ() - getZ(), target.getX() - getX())
                            * 180.0 / Math.PI) - 90.0F;
                    // Turn into the throw gradually; snapping the body every tick looks robotic.
                    float smoothYaw = Mth.approachDegrees(getYRot(), wantedYaw, 9.0F);
                    setYRot(smoothYaw);
                    yBodyRot = smoothYaw;
                    yHeadRot = smoothYaw;
                }
            }
            if (++ticks == WINDUP && target != null) {
                HarpoonEntity h = new HarpoonEntity(ButcherMod.HARPOON.get(), level());
                h.setOwner(ButcherEntity.this);
                h.setPos(handPosition(position(), yBodyRot * ((float) Math.PI / 180F)));
                Vec3 aim = target.getBoundingBox().getCenter().subtract(h.position());
                h.shoot(aim.x, aim.y, aim.z, 1.6F, 0.5F);
                level().addFreshEntity(h);
                harpoon = h;
                harpoonCooldown = ButcherConfig.HARPOON_COOLDOWN.get() * 20;
                entityData.set(HARPOON_OUT, true);
                playSound(getHarpoonLaunchSound(), 1.5F, 0.7F);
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
            slashCooldown = ButcherConfig.SLASH_COOLDOWN.get() * 20;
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
                playSound(getActionImpactSound(), 1.0F, 0.6F);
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
            entityData.set(STATE, IDLE);
        }
    }
}
