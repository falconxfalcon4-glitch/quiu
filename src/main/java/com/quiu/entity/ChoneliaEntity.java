package com.quiu.entity;

import java.util.EnumSet;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.ai.pathing.AmphibiousSwimNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Chelonia: tortuga-reptil que se arrastra.
 *
 * - Inmune a flechas y a cualquier dano que no sea cuerpo a cuerpo (solo /kill y vacio la matan).
 * - Pasiva de lejos: solo te ataca si te acercas mucho (TRIGGER_DISTANCE).
 * - Ataque LENTO: carga ~1 s (animacion "attack") y luego espera ATTACK_COOLDOWN ticks.
 * - ATTACK_DAMAGE 25.5: con armadura de diamante completa + Proteccion III en las 4 piezas
 *   (dificultad Normal) hace ~6 de dano = 3 corazones. En Dificil sube, en Facil baja.
 *
 * Animaciones (animation.chelonia.*): idle, walk (arrastrarse), attack, hurt, death.
 */
public class ChoneliaEntity extends PathAwareEntity implements GeoEntity {
    public static final double ATTACK_DAMAGE = 25.5;
    public static final double MAX_HEALTH = 60.0;
    /** Distancia (bloques) a la que te "siente" y se activa. */
    public static final double TRIGGER_DISTANCE = 3.5;
    /** Si te alejas mas de esto, te suelta. */
    public static final double LOSE_DISTANCE = 12.0;
    /** Duracion de la animacion attack (1.6 s). */
    public static final int ATTACK_ANIM_TICKS = 32;
    /** Tick de la animacion en que da el golpe (el embiste, ~0.95 s). */
    public static final int ATTACK_HIT_TICK = 19;
    /** Espera entre ataques (2.5 s). */
    public static final int ATTACK_COOLDOWN = 50;
    private static final int DEATH_TICKS = 44;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.chelonia.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.chelonia.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.chelonia.attack");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.chelonia.hurt");
    private static final RawAnimation DEATH = RawAnimation.begin().then("animation.chelonia.death", Animation.LoopType.HOLD_ON_LAST_FRAME);

    public ChoneliaEntity(EntityType<? extends ChoneliaEntity> type, World world) {
        super(type, world);
        this.setPathfindingPenalty(PathNodeType.WATER, 0.0F);
    }

    // ---------------------------------------------------------------- anfibia

    @Override
    protected EntityNavigation createNavigation(World world) {
        return new AmphibiousSwimNavigation(this, world);
    }

    @Override
    public boolean canBreatheInWater() {
        return true;
    }

    /** En el agua nada con soltura (sin esto un mob terrestre casi no avanza bajo el agua). */
    @Override
    public void travel(Vec3d movementInput) {
        if (this.isLogicalSideForUpdatingMovement() && this.isTouchingWater()) {
            this.updateVelocity(this.getMovementSpeed() * 0.2F, movementInput);
            this.move(MovementType.SELF, this.getVelocity());
            this.setVelocity(this.getVelocity().multiply(0.9));
        } else {
            super.travel(movementInput);
        }
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, MAX_HEALTH)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.12)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, ATTACK_DAMAGE)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.7)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 16.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(2, new SlowAttackGoal(this));
        this.goalSelector.add(3, new WanderAroundFarGoal(this, 0.6));
        this.goalSelector.add(4, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(5, new LookAroundGoal(this));
        // Si le pegas cuerpo a cuerpo, te persigue.
        this.targetSelector.add(1, new RevengeGoal(this));
        // Solo elige objetivo si el jugador esta MUY cerca.
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 1, true, false,
                p -> this.squaredDistanceTo(p) <= TRIGGER_DISTANCE * TRIGGER_DISTANCE));
    }

    // ---------------------------------------------------------------- dano recibido

    /** Solo cuerpo a cuerpo: un LivingEntity golpeando directamente (espada, mano, hacha, maza...). */
    private static boolean isMelee(DamageSource source) {
        Entity attacker = source.getAttacker();
        return attacker instanceof net.minecraft.entity.LivingEntity
                && source.getSource() == attacker
                && !source.isIn(DamageTypeTags.IS_PROJECTILE)
                && !source.isIn(DamageTypeTags.IS_EXPLOSION);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        // /kill y vacio siguen funcionando; todo lo demas que no sea melee rebota (flechas incluidas).
        if (!source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY) && !isMelee(source)) {
            return false;
        }
        boolean hit = super.damage(source, amount);
        if (hit && !this.getWorld().isClient() && this.isAlive()) {
            this.triggerAnim("hurt_controller", "hurt");
        }
        return hit;
    }

    // ---------------------------------------------------------------- ataque lento

    @Override
    protected void mobTick() {
        super.mobTick();
        LivingEntity target = this.getTarget();
        if (target != null && this.squaredDistanceTo(target) > LOSE_DISTANCE * LOSE_DISTANCE) {
            this.setTarget(null);
        }
    }

    private static class SlowAttackGoal extends Goal {
        private final ChoneliaEntity mob;
        private int cooldown = 0;
        private int windup = -1; // -1 = no esta atacando

        SlowAttackGoal(ChoneliaEntity mob) {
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
        public void stop() {
            windup = -1;
            mob.getNavigation().stop();
        }

        private boolean inReach(LivingEntity t, double extra) {
            return mob.getBoundingBox().expand(1.0 + extra, 0.3, 1.0 + extra).intersects(t.getBoundingBox());
        }

        @Override
        public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) return;
            mob.getLookControl().lookAt(t, 20.0F, 20.0F);
            if (cooldown > 0) cooldown--;

            if (windup >= 0) {
                // Esta cargando el golpe: se queda quieto y embiste en ATTACK_HIT_TICK.
                mob.getNavigation().stop();
                windup++;
                if (windup == ATTACK_HIT_TICK) {
                    if (inReach(t, 0.6)) {
                        mob.tryAttack(t);
                    }
                }
                if (windup >= ATTACK_ANIM_TICKS) {
                    windup = -1;
                    cooldown = ATTACK_COOLDOWN;
                }
                return;
            }

            if (inReach(t, 0.0)) {
                mob.getNavigation().stop();
                if (cooldown <= 0) {
                    windup = 0;
                    mob.triggerAnim("attack_controller", "attack");
                }
            } else {
                mob.getNavigation().startMovingTo(t, 1.0);
            }
        }
    }

    // ---------------------------------------------------------------- muerte y sonidos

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
        return SoundEvents.ENTITY_TURTLE_AMBIENT_LAND;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_TURTLE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_TURTLE_DEATH;
    }

    // ---------------------------------------------------------------- animaciones

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 8, state -> {
            if (this.isDead()) {
                return state.setAndContinue(DEATH);
            }
            return state.setAndContinue(state.isMoving() ? WALK : IDLE);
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
