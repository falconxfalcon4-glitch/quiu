package com.quiu.entity;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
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
 * Gigantoceratops: triceratops enorme que te EMBISTE y te EMPUJA muy lejos.
 *
 * Ciclo de embestida (se activa cuando te ve entre CHARGE_MIN_DISTANCE y CHARGE_MAX_DISTANCE):
 *   1) WINDUP  (1.2 s): se queda quieto, ruge y escarba el suelo con la cabeza baja (te da tiempo a esquivar).
 *   2) CHARGE  (hasta ~1.4 s): corre en linea recta hacia donde estabas. Quien toque (jugadores y mobs)
 *      recibe CHARGE_DAMAGE y sale volando (CHARGE_KNOCKBACK_H / _V: ~15-20 bloques).
 *   3) RECOVER (2.5 s): queda agotado y quieto (momento para contraatacar). Luego espera CHARGE_COOLDOWN.
 * De cerca (sin embestida) da cornadas (animacion attack) con GORE_DAMAGE y empujon medio.
 * Vida alta (MAX_HEALTH) y casi no retrocede cuando lo golpean.
 *
 * Animaciones (animation.gigantoceratops.*): idle, walk, charge, windup, attack, recover, hurt, death.
 */
public class GigantoceratopsEntity extends HostileEntity implements GeoEntity {
    public static final double MAX_HEALTH = 90.0;
    public static final double GORE_DAMAGE = 14.0;           // cornada: 7 corazones (sin armadura)
    public static final float CHARGE_DAMAGE = 18.0F;         // embestida: 9 corazones (sin armadura)
    public static final double AGGRO_DISTANCE = 18.0;
    public static final double CHARGE_MIN_DISTANCE = 6.0;
    public static final double CHARGE_MAX_DISTANCE = 24.0;
    public static final int WINDUP_TICKS = 24;               // = animacion windup (1.2 s)
    public static final double CHARGE_SPEED = 0.75;          // bloques por tick (15 bloques/s)
    public static final int CHARGE_MAX_TICKS = 28;           // ~21 bloques de recorrido maximo
    public static final int RECOVER_TICKS = 50;
    public static final int CHARGE_COOLDOWN = 60;
    /** Empujon de la embestida (muy lejos): horizontal y vertical. */
    public static final double CHARGE_KNOCKBACK_H = 2.0;
    public static final double CHARGE_KNOCKBACK_V = 0.8;
    /** Empujon extra de la cornada. */
    public static final double GORE_KNOCKBACK_H = 1.2;
    public static final double GORE_KNOCKBACK_V = 0.5;
    public static final int ATTACK_ANIM_TICKS = 20;
    public static final int ATTACK_HIT_TICK = 9;
    public static final int ATTACK_COOLDOWN = 30;
    private static final int DEATH_TICKS = 44;

    public static final int STATE_NORMAL = 0;
    public static final int STATE_WINDUP = 1;
    public static final int STATE_CHARGE = 2;
    public static final int STATE_RECOVER = 3;

    private static final TrackedData<Integer> STATE =
            DataTracker.registerData(GigantoceratopsEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.gigantoceratops.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.gigantoceratops.walk");
    private static final RawAnimation CHARGE = RawAnimation.begin().thenLoop("animation.gigantoceratops.charge");
    private static final RawAnimation WINDUP = RawAnimation.begin().then("animation.gigantoceratops.windup", Animation.LoopType.HOLD_ON_LAST_FRAME);
    private static final RawAnimation RECOVER = RawAnimation.begin().thenLoop("animation.gigantoceratops.recover");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.gigantoceratops.attack");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.gigantoceratops.hurt");
    private static final RawAnimation DEATH = RawAnimation.begin().then("animation.gigantoceratops.death", Animation.LoopType.HOLD_ON_LAST_FRAME);

    private int stateTicks = 0;
    private int chargeCooldown = 0;
    private Vec3d chargeDir = Vec3d.ZERO;
    private final Set<UUID> chargeHit = new HashSet<>();

    public GigantoceratopsEntity(EntityType<? extends GigantoceratopsEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, MAX_HEALTH)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.22)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, GORE_DAMAGE)
                .add(EntityAttributes.GENERIC_ARMOR, 8.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.9)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.6);
    }

    // ---------------------------------------------------------------- estado (sincronizado)

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(STATE, STATE_NORMAL);
    }

    public int getChargeState() {
        return this.dataTracker.get(STATE);
    }

    private void setChargeState(int state) {
        this.dataTracker.set(STATE, state);
        this.stateTicks = 0;
    }

    @Override
    protected boolean isImmobile() {
        int s = this.getChargeState();
        // Ojo: cuando isImmobile() es true, vanilla NO ejecuta mobTick()/goals. Por eso la maquina de
        // estados de la embestida NO vive en mobTick() (se congelaba en WINDUP): vive en tick().
        return super.isImmobile() || s != STATE_NORMAL;
    }

    // ---------------------------------------------------------------- IA

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new SwimGoal(this));
        this.goalSelector.add(2, new ChaseAndGoreGoal(this));
        this.goalSelector.add(4, new WanderAroundFarGoal(this, 0.6));
        this.goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 10.0F));
        this.goalSelector.add(6, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 1, true, false,
                p -> this.squaredDistanceTo(p) <= (AGGRO_DISTANCE + 6.0) * (AGGRO_DISTANCE + 6.0)));
    }

    /** Persigue al objetivo y, de cerca, le da cornadas. Solo actua en estado NORMAL. */
    private static class ChaseAndGoreGoal extends Goal {
        private final GigantoceratopsEntity mob;
        private int cooldown = 0;
        private int windup = -1;

        ChaseAndGoreGoal(GigantoceratopsEntity mob) {
            this.mob = mob;
            this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity t = mob.getTarget();
            return mob.getChargeState() == STATE_NORMAL && t != null && t.isAlive();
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
            return mob.getBoundingBox().expand(1.1 + extra, 0.4, 1.1 + extra).intersects(t.getBoundingBox());
        }

        @Override
        public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) return;
            mob.getLookControl().lookAt(t, 30.0F, 30.0F);
            if (cooldown > 0) cooldown--;

            if (windup >= 0) {
                mob.getNavigation().stop();
                windup++;
                if (windup == ATTACK_HIT_TICK && inReach(t, 0.6)) {
                    if (mob.tryAttack(t)) {
                        mob.knock(t, t.getPos().subtract(mob.getPos()), GORE_KNOCKBACK_H, GORE_KNOCKBACK_V);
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
                mob.getNavigation().startMovingTo(t, 1.1);
            }
        }
    }

    // ---------------------------------------------------------------- embestida

    /**
     * La maquina de estados corre en tick() (siempre, aunque el mob este "inmovil"), no en mobTick():
     * vanilla se salta mobTick() mientras isImmobile() es true y el mob se quedaba congelado.
     */
    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient() || !this.isAlive()) return;

        if (this.chargeCooldown > 0) this.chargeCooldown--;

        LivingEntity target = this.getTarget();
        switch (this.getChargeState()) {
            case STATE_NORMAL -> {
                if (target != null && target.isAlive() && this.chargeCooldown <= 0) {
                    double d2 = this.squaredDistanceTo(target);
                    if (d2 >= CHARGE_MIN_DISTANCE * CHARGE_MIN_DISTANCE
                            && d2 <= CHARGE_MAX_DISTANCE * CHARGE_MAX_DISTANCE
                            && this.isOnGround()
                            && this.canSee(target)) {
                        startWindup();
                    }
                }
            }
            case STATE_WINDUP -> tickWindup(target);
            case STATE_CHARGE -> tickCharge();
            case STATE_RECOVER -> {
                this.stateTicks++;
                this.getNavigation().stop();
                if (this.stateTicks >= RECOVER_TICKS) {
                    endCharge();
                }
            }
            default -> { }
        }
    }

    /** Vuelve a la normalidad y retoma la persecucion (aunque la victima haya salido volando lejos). */
    private void endCharge() {
        setChargeState(STATE_NORMAL);
        this.chargeCooldown = CHARGE_COOLDOWN;
        this.setVelocity(0, this.getVelocity().y, 0);
        LivingEntity t = this.getTarget();
        if (t == null || !t.isAlive()) {
            PlayerEntity p = this.getWorld().getClosestPlayer(this, 32.0);
            if (p != null && !p.isCreative() && !p.isSpectator()) {
                this.setTarget(p);
            }
        }
    }

    private void startWindup() {
        this.getNavigation().stop();
        setChargeState(STATE_WINDUP);
        this.playSound(SoundEvents.ENTITY_RAVAGER_ROAR, 2.0F, 0.7F);
    }

    private void faceDirection(Vec3d dir) {
        float yaw = (float) (MathHelper.atan2(dir.z, dir.x) * 57.2957763671875) - 90.0F;
        this.setYaw(yaw);
        this.bodyYaw = yaw;
        this.headYaw = yaw;
    }

    private void tickWindup(LivingEntity target) {
        this.stateTicks++;
        this.getNavigation().stop();
        if (target == null || !target.isAlive()) {
            // El objetivo desaparecio: cancela.
            setChargeState(STATE_NORMAL);
            this.chargeCooldown = 20;
            return;
        }
        Vec3d to = new Vec3d(target.getX() - this.getX(), 0, target.getZ() - this.getZ());
        if (to.lengthSquared() > 1.0E-4) faceDirection(to.normalize());

        // Polvo mientras escarba.
        if (this.getWorld() instanceof ServerWorld sw && this.stateTicks % 4 == 0) {
            sw.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 0.1, this.getZ(),
                    4, 0.8, 0.05, 0.8, 0.01);
        }

        if (this.stateTicks >= WINDUP_TICKS) {
            // Fija la direccion hacia donde esta ahora: si te mueves, la esquivas.
            this.chargeDir = to.lengthSquared() > 1.0E-4 ? to.normalize() : Vec3d.fromPolar(0.0F, this.getYaw());
            this.chargeHit.clear();
            setChargeState(STATE_CHARGE);
        }
    }

    private void tickCharge() {
        this.stateTicks++;
        this.getNavigation().stop();
        faceDirection(this.chargeDir);
        this.setVelocity(this.chargeDir.x * CHARGE_SPEED, this.getVelocity().y, this.chargeDir.z * CHARGE_SPEED);

        boolean hitSomeone = false;
        List<Entity> found = this.getWorld().getOtherEntities(this, this.getBoundingBox().expand(0.5, 0.2, 0.5),
                e -> e instanceof LivingEntity le && le.isAlive() && !(e instanceof GigantoceratopsEntity)
                        && !(e instanceof PlayerEntity p && (p.isCreative() || p.isSpectator())));
        for (Entity e : found) {
            if (this.chargeHit.contains(e.getUuid())) continue;
            this.chargeHit.add(e.getUuid());
            LivingEntity victim = (LivingEntity) e;
            if (victim.damage(this.getDamageSources().mobAttack(this), CHARGE_DAMAGE)) {
                knock(victim, this.chargeDir, CHARGE_KNOCKBACK_H, CHARGE_KNOCKBACK_V);
                hitSomeone = true;
                if (this.getWorld() instanceof ServerWorld sw) {
                    sw.spawnParticles(ParticleTypes.EXPLOSION, victim.getX(), victim.getBodyY(0.5), victim.getZ(), 1, 0, 0, 0, 0);
                }
                this.playSound(SoundEvents.ENTITY_IRON_GOLEM_ATTACK, 2.0F, 0.6F);
            }
        }

        boolean wall = this.stateTicks > 4 && this.horizontalCollision;
        if (hitSomeone || wall || this.stateTicks >= CHARGE_MAX_TICKS) {
            if (wall) this.playSound(SoundEvents.BLOCK_ANVIL_LAND, 0.8F, 0.6F);
            setChargeState(STATE_RECOVER);
            this.setVelocity(0, this.getVelocity().y, 0);
        }
    }

    /** Empuja a 'victim' en la direccion 'dir' (horizontal) respetando su resistencia al empuje. */
    private void knock(LivingEntity victim, Vec3d dir, double horizontal, double vertical) {
        Vec3d d = new Vec3d(dir.x, 0, dir.z);
        if (d.lengthSquared() < 1.0E-6) return;
        d = d.normalize();
        double resist = 1.0 - MathHelper.clamp(victim.getAttributeValue(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE), 0.0, 1.0);
        victim.setVelocity(d.x * horizontal * resist, vertical * Math.max(resist, 0.3), d.z * horizontal * resist);
        victim.setOnGround(false);
        victim.velocityModified = true;
    }

    // ---------------------------------------------------------------- dano y muerte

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

    // ---------------------------------------------------------------- sonidos

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_RAVAGER_DEATH;
    }

    // ---------------------------------------------------------------- animaciones

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, state -> {
            if (this.isDead()) {
                return state.setAndContinue(DEATH);
            }
            switch (this.getChargeState()) {
                case STATE_WINDUP:
                    return state.setAndContinue(WINDUP);
                case STATE_CHARGE:
                    return state.setAndContinue(CHARGE);
                case STATE_RECOVER:
                    return state.setAndContinue(RECOVER);
                default:
                    return state.setAndContinue(state.isMoving() || this.limbAnimator.getSpeed() > 0.02F ? WALK : IDLE);
            }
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
