package com.quiu.entity;

import com.quiu.QuiuMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.control.FlightMoveControl;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.FlyGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.pathing.BirdNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/**
 * DACTYLO BEBE: dinosaurio volador. Nunca se posa: vuela a unos bloques del suelo y
 * dispara cubos morados con el mismo ritmo que un esqueleto.
 */
public class DactyloBebeEntity extends PathAwareEntity implements GeoEntity {
    /**
     * Vida 12: una flecha con Poder III a tension maxima hace 12 como minimo
     * (base 2.0 + 2.0 de Poder III = 4.0, x3 de velocidad), asi que la mata de un golpe.
     */
    public static final double MAX_HEALTH = 12.0;
    /** Velocidad del cubo (la flecha de esqueleto sale a 1.6). */
    public static final float SHOT_SPEED = 1.6F;
    /** Ticks de "carga" antes de disparar (el esqueleto tensa el arco 20 ticks). */
    private static final int WINDUP = 20;
    /** Ticks que dura la animacion de muerte antes de desaparecer. */
    private static final int DEATH_TICKS = 30;
    /** Altura sobre el objetivo a la que vuela cuando ataca. */
    private static final double ATTACK_HEIGHT = 3.0;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.dactylo_bebe.idle");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("animation.dactylo_bebe.fly");
    private static final RawAnimation SHOOT = RawAnimation.begin().thenPlay("animation.dactylo_bebe.shoot");
    private static final RawAnimation DEATH = RawAnimation.begin().then("animation.dactylo_bebe.death", Animation.LoopType.HOLD_ON_LAST_FRAME);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public DactyloBebeEntity(EntityType<? extends DactyloBebeEntity> type, World world) {
        super(type, world);
        this.moveControl = new FlightMoveControl(this, 20, true);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, MAX_HEALTH)
                .add(EntityAttributes.GENERIC_FLYING_SPEED, 0.6)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 28.0);
    }

    @Override
    protected EntityNavigation createNavigation(World world) {
        BirdNavigation nav = new BirdNavigation(this, world);
        nav.setCanPathThroughDoors(false);
        nav.setCanSwim(false);
        nav.setCanEnterOpenDoors(true);
        return nav;
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new ShootGoal(this));
        this.goalSelector.add(2, new FlyGoal(this, 1.0));
        this.goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 12.0F));
        this.goalSelector.add(4, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
    }

    /** Si hay suelo (o agua) muy cerca por debajo, sube. Asi nunca se posa. */
    @Override
    public void tickMovement() {
        super.tickMovement();
        if (this.getWorld().isClient() || !this.isAlive()) return;
        boolean groundNear = this.isOnGround();
        for (int i = 1; i <= 3 && !groundNear; i++) {
            if (!this.getWorld().getBlockState(this.getBlockPos().down(i)).isAir()) {
                groundNear = true;
            }
        }
        if (groundNear) {
            Vec3d v = this.getVelocity();
            this.setVelocity(v.x, Math.min(v.y + 0.08, 0.25), v.z);
        }
    }

    /** Dispara un cubo morado hacia el objetivo. */
    private void shootAt(LivingEntity target) {
        if (this.getWorld().isClient()) return;
        DactyloCuboEntity cube = new DactyloCuboEntity(QuiuMod.DACTYLO_CUBO, this.getWorld());
        cube.setOwner(this);
        Vec3d from = new Vec3d(this.getX(), this.getEyeY() - 0.1, this.getZ());
        cube.setPosition(from);
        double dx = target.getX() - from.x;
        double dy = target.getBodyY(0.5) - from.y;
        double dz = target.getZ() - from.z;
        float spread = 14 - this.getWorld().getDifficulty().getId() * 4;
        cube.setVelocity(dx, dy, dz, SHOT_SPEED, spread);
        this.getWorld().spawnEntity(cube);
        this.playSound(SoundEvents.ENTITY_SHULKER_SHOOT, 1.0F, 1.4F);
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        this.setNoGravity(false);   // muerto, cae al suelo
    }

    /** Alarga la muerte para que se vea la animacion completa. */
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
        return SoundEvents.ENTITY_BAT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_BAT_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, state -> {
            if (this.isDead()) {
                return state.setAndContinue(DEATH);
            }
            return state.setAndContinue(this.getVelocity().lengthSquared() > 0.004 ? FLY : IDLE);
        }));
        controllers.add(new AnimationController<>(this, "attack_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("shoot", SHOOT));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /** Ataque a distancia: se acerca, se coloca arriba del jugador y dispara con el ritmo del esqueleto. */
    static class ShootGoal extends Goal {
        private final DactyloBebeEntity mob;
        private int cooldown = 20;
        private int windup = 0;
        private int repath = 0;

        ShootGoal(DactyloBebeEntity mob) {
            this.mob = mob;
            this.setControls(EnumSet.of(Goal.Control.MOVE, Goal.Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity t = this.mob.getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public boolean shouldContinue() {
            return this.canStart();
        }

        @Override
        public void start() {
            this.cooldown = 20;
            this.windup = 0;
        }

        @Override
        public void stop() {
            this.windup = 0;
            this.mob.getNavigation().stop();
        }

        public boolean shouldRunEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = this.mob.getTarget();
            if (t == null) return;
            this.mob.getLookControl().lookAt(t, 30.0F, 30.0F);

            double d2 = this.mob.squaredDistanceTo(t);
            boolean see = this.mob.getVisibilityCache().canSee(t);

            // Movimiento (se recalcula cada 10 ticks para no gastar de mas).
            if (--this.repath <= 0) {
                this.repath = 10;
                double wantY = t.getY() + ATTACK_HEIGHT;
                if (d2 > 14 * 14 || !see) {
                    this.mob.getNavigation().startMovingTo(t.getX(), wantY, t.getZ(), 1.0);
                } else if (d2 < 7 * 7) {
                    Vec3d away = this.mob.getPos().subtract(t.getPos()).normalize().multiply(6.0);
                    this.mob.getNavigation().startMovingTo(this.mob.getX() + away.x, wantY, this.mob.getZ() + away.z, 1.0);
                } else if (Math.abs(this.mob.getY() - wantY) > 1.5) {
                    this.mob.getNavigation().startMovingTo(this.mob.getX(), wantY, this.mob.getZ(), 0.8);
                } else {
                    this.mob.getNavigation().stop();
                }
            }

            // Disparo: espera (cooldown) + carga de 20 ticks, igual que el esqueleto.
            if (this.windup > 0) {
                if (--this.windup == 0) {
                    if (see) this.mob.shootAt(t);
                    this.cooldown = this.mob.getWorld().getDifficulty() == Difficulty.HARD ? 20 : 40;
                }
            } else if (see && d2 <= 24 * 24 && --this.cooldown <= 0) {
                this.windup = WINDUP;
                this.mob.triggerAnim("attack_controller", "shoot");
            }
        }
    }
}
