package com.example.butchermod;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** A planted pencil: never moves, whacks any hostile mob that comes within reach. */
public class SmallPenangEntity extends PathfinderMob {
    public SmallPenangEntity(EntityType<? extends SmallPenangEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    /** Texture index into the same nine-expression face atlas as the large pencil. */
    public int getMoodIndex() {
        if (hurtTime > 0) return 8;
        if (getTarget() != null) return 0;
        return (tickCount / 90) % 2 == 0 ? 1 : 2;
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
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.FOLLOW_RANGE, 3.5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new WhackGoal());
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                e -> e instanceof Enemy && !(e instanceof NeutralMob n && !n.isAngry())));
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    public void travel(Vec3 input) {
        setDeltaMovement(0, getDeltaMovement().y, 0); // falls if dug out, never walks or slides
        super.travel(Vec3.ZERO);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    private class WhackGoal extends Goal {
        private int cooldown;

        WhackGoal() {
            setFlags(EnumSet.of(Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (cooldown > 0) {
                cooldown--;
            } else if (distanceTo(target) <= 3.5F && hasLineOfSight(target)) {
                swing(InteractionHand.MAIN_HAND);
                playSound(SoundEvents.WOOD_HIT, 0.8F, 1.4F);
                doHurtTarget(target);
                cooldown = 20;
            }
        }
    }
}
