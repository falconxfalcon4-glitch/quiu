package com.quiu.entity;

import java.util.EnumSet;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.control.MoveControl;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimAroundGoal;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.SwimNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WaterCreatureEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Narval: mob acuatico que te EMBISTE con el cuerno.
 *
 * Ciclo de ataque (RamGoal): persigue -> se echa hacia atras (animacion "attack", ~0.45 s)
 * -> sale disparado en linea recta hacia ti -> si la punta del cuerno te toca, hace dano y te empuja
 * -> descansa un momento y vuelve a empezar.
 *
 * Animaciones (animation.narval.*): idle, swim, attack, hurt, death.
 */
public class NarvalEntity extends WaterCreatureEntity implements GeoEntity {
    public static final double MAX_HEALTH = 40.0;
    public static final double ATTACK_DAMAGE = 8.0;
    /** Desde que distancia (bloques) empieza a cargar. */
    public static final double RAM_START_DISTANCE = 10.0;
    /** Ticks de preparacion (se echa hacia atras). */
    public static final int WINDUP_TICKS = 9;
    /** Maximo de ticks que dura la embestida. */
    public static final int CHARGE_TICKS = 14;
    /** Velocidad de la embestida (bloques por tick). */
    public static final double CHARGE_SPEED = 0.95;
    /** Espera entre embestidas (2.5 s). */
    public static final int RAM_COOLDOWN = 50;
    /** Distancia desde el centro del mob hasta la punta del cuerno. */
    public static final double HORN_REACH = 1.9;
    private static final int DEATH_TICKS = 36;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.narval.idle");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("animation.narval.swim");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.narval.attack");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.narval.hurt");
    private static final RawAnimation DEATH = RawAnimation.begin().then("animation.narval.death", Animation.LoopType.HOLD_ON_LAST_FRAME);

    private int ramCooldown = 0;

    public NarvalEntity(EntityType<? extends NarvalEntity> type, World world) {
        super(type, world);
        this.moveControl = new NarvalMoveControl(this);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, MAX_HEALTH)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, ATTACK_DAMAGE)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.3)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0);
    }

    /** Aparece solo en agua con al menos 2 bloques de profundidad. */
    public static boolean canSpawnInWater(EntityType<? extends MobEntity> type, WorldAccess world,
                                          SpawnReason reason, BlockPos pos, Random random) {
        return world.getFluidState(pos).isIn(FluidTags.WATER)
                && world.getFluidState(pos.up()).isIn(FluidTags.WATER);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new RamGoal(this));
        this.goalSelector.add(3, new SwimAroundGoal(this, 1.0, 10));
        this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 12.0F));
        this.goalSelector.add(5, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 10, true, false,
                p -> p.isTouchingWater()));
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new SwimNavigation(this, world);
    }

    // ---------------------------------------------------------------- movimiento en agua

    @Override
    public void travel(Vec3d movementInput) {
        if (this.isLogicalSideForUpdatingMovement() && this.isTouchingWater()) {
            // La velocidad la manda NarvalMoveControl / RamGoal; aqui solo se mueve y se frena un poco.
            this.move(MovementType.SELF, this.getVelocity());
            this.setVelocity(this.getVelocity().multiply(0.94));
            this.updateLimbs(false);
        } else {
            super.travel(movementInput);
        }
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (ramCooldown > 0) ramCooldown--;
        LivingEntity target = this.getTarget();
        if (target != null && !target.isAlive()) {
            this.setTarget(null);
        }
    }

    private static class NarvalMoveControl extends MoveControl {
        private final NarvalEntity narval;

        NarvalMoveControl(NarvalEntity narval) {
            super(narval);
            this.narval = narval;
        }

        @Override
        public void tick() {
            if (this.state == MoveControl.State.MOVE_TO && !narval.getNavigation().isIdle()) {
                double dx = this.targetX - narval.getX();
                double dy = this.targetY - narval.getY();
                double dz = this.targetZ - narval.getZ();
                double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (len < 0.4) {
                    this.state = MoveControl.State.WAIT;
                    return;
                }
                double max = this.speed * narval.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
                Vec3d want = new Vec3d(dx / len * max, dy / len * max, dz / len * max);
                Vec3d v = narval.getVelocity();
                narval.setVelocity(v.add(want.subtract(v).multiply(0.08)));
                if (dx != 0.0 || dz != 0.0) {
                    float yaw = (float) (MathHelper.atan2(dz, dx) * 57.29577951308232) - 90.0F;
                    narval.setYaw(this.wrapDegrees(narval.getYaw(), yaw, 12.0F));
                    narval.bodyYaw = narval.getYaw();
                }
            }
        }
    }

    // ---------------------------------------------------------------- embestida

    private static class RamGoal extends Goal {
        private enum Phase { CHASE, WINDUP, CHARGE, RECOVER }

        private final NarvalEntity mob;
        private Phase phase = Phase.CHASE;
        private int timer = 0;
        private Vec3d chargeDir = Vec3d.ZERO;
        private boolean hit = false;

        RamGoal(NarvalEntity mob) {
            this.mob = mob;
            this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity t = mob.getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public boolean shouldContinue() {
            return canStart();
        }

        @Override
        public void start() {
            phase = Phase.CHASE;
            timer = 0;
        }

        @Override
        public void stop() {
            phase = Phase.CHASE;
            mob.getNavigation().stop();
        }

        private void faceDirection(Vec3d dir) {
            float yaw = (float) (MathHelper.atan2(dir.z, dir.x) * 57.29577951308232) - 90.0F;
            mob.setYaw(yaw);
            mob.bodyYaw = yaw;
            mob.headYaw = yaw;
        }

        private Vec3d centerOf(Entity e) {
            return new Vec3d(e.getX(), e.getY() + e.getHeight() * 0.5, e.getZ());
        }

        @Override
        public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) return;
            Vec3d mobCenter = centerOf(mob);
            Vec3d toTarget = centerOf(t).subtract(mobCenter);
            double dist = toTarget.length();

            switch (phase) {
                case CHASE -> {
                    mob.getLookControl().lookAt(t, 30.0F, 30.0F);
                    mob.getNavigation().startMovingTo(t, 1.2);
                    if (mob.ramCooldown <= 0 && dist <= RAM_START_DISTANCE && mob.isTouchingWater()
                            && t.isTouchingWater() && mob.canSee(t)) {
                        phase = Phase.WINDUP;
                        timer = 0;
                        mob.getNavigation().stop();
                        mob.triggerAnim("attack_controller", "attack");
                    }
                }
                case WINDUP -> {
                    // Se queda casi quieto, apuntando, y se echa un poco hacia atras.
                    if (dist > 0.001) faceDirection(toTarget);
                    Vec3d back = toTarget.normalize().multiply(-0.03);
                    mob.setVelocity(mob.getVelocity().multiply(0.6).add(back));
                    timer++;
                    if (timer >= WINDUP_TICKS) {
                        chargeDir = dist > 0.001 ? toTarget.normalize() : Vec3d.fromPolar(0, mob.getYaw());
                        phase = Phase.CHARGE;
                        timer = 0;
                        hit = false;
                        mob.playSound(SoundEvents.ENTITY_DOLPHIN_JUMP, 1.0F, 0.7F);
                    }
                }
                case CHARGE -> {
                    faceDirection(chargeDir);
                    mob.setVelocity(chargeDir.multiply(CHARGE_SPEED));
                    timer++;
                    Vec3d tip = mobCenter.add(chargeDir.multiply(HORN_REACH));
                    Box tipBox = new Box(tip, tip).expand(0.6);
                    if (!hit && t.getBoundingBox().intersects(tipBox)) {
                        hit = true;
                        mob.tryAttack(t);
                        t.takeKnockback(1.2, -chargeDir.x, -chargeDir.z);
                        t.velocityModified = true;
                        mob.playSound(SoundEvents.ENTITY_DOLPHIN_ATTACK, 1.0F, 0.8F);
                    }
                    if (hit || timer >= CHARGE_TICKS || mob.horizontalCollision || !mob.isTouchingWater()) {
                        phase = Phase.RECOVER;
                        timer = 0;
                        mob.ramCooldown = RAM_COOLDOWN;
                    }
                }
                case RECOVER -> {
                    mob.setVelocity(mob.getVelocity().multiply(0.8));
                    timer++;
                    if (timer >= 15) {
                        phase = Phase.CHASE;
                        timer = 0;
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- dano, muerte y sonidos

    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean hit = super.damage(source, amount);
        if (hit && !this.getWorld().isClient() && this.isAlive()) {
            this.triggerAnim("hurt_controller", "hurt");
        }
        return hit;
    }

    @Override
    protected void updatePostDeath() {
        this.deathTime++;
        if (this.deathTime >= DEATH_TICKS && !this.getWorld().isClient() && !this.isRemoved()) {
            this.getWorld().sendEntityStatus(this, (byte) 60);
            this.remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_DOLPHIN_AMBIENT_WATER;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_DOLPHIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_DOLPHIN_DEATH;
    }

    // ---------------------------------------------------------------- animaciones

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 6, state -> {
            if (this.isDead()) {
                return state.setAndContinue(DEATH);
            }
            return state.setAndContinue((state.isMoving() || this.limbAnimator.getSpeed() > 0.02F) ? SWIM : IDLE);
        }));
        controllers.add(new AnimationController<>(this, "attack_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK));
        controllers.add(new AnimationController<>(this, "hurt_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("hurt", HURT));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
