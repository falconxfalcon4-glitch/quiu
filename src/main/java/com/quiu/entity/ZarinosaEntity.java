package com.quiu.entity;

import java.util.EnumSet;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.PounceAtTargetGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityPassengersSetS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.LightType;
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
 * Zarinosa espigueya: bicho de las cuevas que salta a tu cabeza.
 *
 * - Se te sube a la cabeza (queda montada sobre ti), te muerde y te DRENA vida (sin ceguera).
 * - Quien la lleva NO puede quitarsela (sus golpes no le hacen dano): necesitas que OTRA persona la golpee.
 * - Tiene muy poca vida (MAX_HEALTH 4 = 2 corazones), muere facil.
 * - En pantalla, mientras la llevas, los bordes se ponen verdes (ZarinosaOverlay, solo cliente).
 * - Aparece bajo tierra (cuevas) en los biomas de Quiu.
 *
 * Animaciones (animation.zarinosa_espigueya.*): idle, walk, leap, cling, bite, hurt, death.
 */
public class ZarinosaEntity extends HostileEntity implements GeoEntity {
    public static final double MAX_HEALTH = 4.0;
    /** Cada cuantos ticks drena vida (25 = 1.25 s). */
    public static final int DRAIN_INTERVAL = 25;
    /** Dano por drenaje (1.0 = medio corazon). Ignora la armadura. */
    public static final float DRAIN_DAMAGE = 1.0F;
    /** Vida que recupera la zarinosa por cada drenaje. */
    public static final float DRAIN_HEAL = 0.5F;
    /** Aparece solo por debajo de esta altura (cuevas). */
    public static final int CAVE_MAX_Y = 48;
    private static final int DEATH_TICKS = 20;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.zarinosa_espigueya.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.zarinosa_espigueya.walk");
    private static final RawAnimation CLING = RawAnimation.begin().thenLoop("animation.zarinosa_espigueya.cling");
    private static final RawAnimation LEAP = RawAnimation.begin().thenPlay("animation.zarinosa_espigueya.leap");
    private static final RawAnimation BITE = RawAnimation.begin().thenPlay("animation.zarinosa_espigueya.bite");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.zarinosa_espigueya.hurt");
    private static final RawAnimation DEATH = RawAnimation.begin().then("animation.zarinosa_espigueya.death", Animation.LoopType.HOLD_ON_LAST_FRAME);

    /** Jugador al que esta agarrada (para volver a montarse si algo la baja, p. ej. el agua). */
    private UUID attachedTo = null;
    private int drainTimer = 0;

    public ZarinosaEntity(EntityType<? extends ZarinosaEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, MAX_HEALTH)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.32)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 1.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 16.0);
    }

    /** True si la entidad lleva una zarinosa en la cabeza (lo usa tambien el overlay del cliente). */
    public static boolean carriesOne(Entity e) {
        for (Entity p : e.getPassengerList()) {
            if (p instanceof ZarinosaEntity) return true;
        }
        return false;
    }

    /** Aparece bajo tierra (cuevas), con poca luz y no en el agua. */
    public static boolean canSpawnInCave(EntityType<? extends MobEntity> type, WorldAccess world,
                                         SpawnReason reason, BlockPos pos, Random random) {
        return world.getDifficulty() != Difficulty.PEACEFUL
                && pos.getY() < CAVE_MAX_Y
                && world.getFluidState(pos).isEmpty()
                && world.getLightLevel(LightType.BLOCK, pos) <= 7
                && MobEntity.canMobSpawn(type, world, reason, pos, random);
    }

    // ---------------------------------------------------------------- IA

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new LeapGoal(this));
        this.goalSelector.add(2, new ClimbOnHeadGoal(this, 1.3));
        this.goalSelector.add(5, new WanderAroundFarGoal(this, 0.8));
        this.goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(7, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new TargetPlayerGoal(this));
    }

    /** Solo busca jugador si no esta ya agarrada a alguien, y no elige a quien ya lleva otra. */
    private static class TargetPlayerGoal extends ActiveTargetGoal<PlayerEntity> {
        private final ZarinosaEntity zarinosa;

        TargetPlayerGoal(ZarinosaEntity zarinosa) {
            super(zarinosa, PlayerEntity.class, 10, true, false, p -> !carriesOne(p));
            this.zarinosa = zarinosa;
        }

        @Override
        public boolean canStart() {
            return !zarinosa.hasVehicle() && super.canStart();
        }
    }

    /** Salto hacia la cabeza del objetivo (con su animacion). */
    private static class LeapGoal extends PounceAtTargetGoal {
        private final ZarinosaEntity zarinosa;

        LeapGoal(ZarinosaEntity zarinosa) {
            super(zarinosa, 0.5F);
            this.zarinosa = zarinosa;
        }

        @Override
        public boolean canStart() {
            return !zarinosa.hasVehicle() && super.canStart();
        }

        @Override
        public void start() {
            super.start();
            zarinosa.triggerAnim("attack_controller", "leap");
        }
    }

    /**
     * Corre hacia el jugador hasta tenerlo pegado (no se queda "mordiendo" en el suelo a 1.5 bloques
     * como hacia MeleeAttackGoal). El subirse a la cabeza lo hace tryAttach() desde tick().
     */
    private static class ClimbOnHeadGoal extends Goal {
        private final ZarinosaEntity mob;
        private final double speed;
        private int repath = 0;

        ClimbOnHeadGoal(ZarinosaEntity mob, double speed) {
            this.mob = mob;
            this.speed = speed;
            this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity t = mob.getTarget();
            return !mob.hasVehicle() && t instanceof PlayerEntity && t.isAlive();
        }

        @Override
        public boolean shouldContinue() {
            return canStart();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) return;
            mob.getLookControl().lookAt(t, 30.0F, 30.0F);
            if (--repath <= 0) {
                repath = 4;
                mob.getNavigation().startMovingTo(t, speed);
            }
            // Si ya esta lo bastante cerca, se sube (por si el tick de la entidad aun no lo hizo).
            if (t instanceof PlayerEntity p) mob.tryAttach(p);
        }
    }

    /** Intenta subirse a la cabeza del jugador. Devuelve true si quedo montada. */
    private boolean tryAttach(PlayerEntity p) {
        if (this.hasVehicle() || !p.isAlive() || p.isSpectator() || carriesOne(p)) return false;
        // Margen generoso: en el suelo ella queda a ~1 bloque del jugador y la cabeza esta 1.8 mas arriba.
        if (!this.getBoundingBox().expand(0.9, 1.0, 0.9).intersects(p.getBoundingBox())) return false;
        if (this.startRiding(p, true)) {
            syncRider(p);
            this.attachedTo = p.getUuid();
            this.drainTimer = 0;
            this.setTarget(null);
            this.getNavigation().stop();
            this.playSound(SoundEvents.ENTITY_SLIME_SQUISH, 1.0F, 1.2F);
            return true;
        }
        return false;
    }

    /**
     * El servidor avisa de los pasajeros a los demas jugadores, pero NO al propio jugador que la carga.
     * Sin este paquete, su pantalla nunca se entera de que la lleva en la cabeza.
     */
    private static void syncRider(Entity vehicle) {
        if (vehicle instanceof ServerPlayerEntity player && player.networkHandler != null) {
            player.networkHandler.sendPacket(new EntityPassengersSetS2CPacket(player));
        }
    }

    /** Al bajarse (muerte, desaparicion, etc.) tambien hay que avisarle. */
    @Override
    public void stopRiding() {
        Entity vehicle = this.getVehicle();
        super.stopRiding();
        if (vehicle != null) syncRider(vehicle);
    }

    /** Mira siempre hacia donde mira la cabeza que la lleva (se ejecuta en servidor y cliente). */
    @Override
    public void tickRiding() {
        super.tickRiding();
        if (this.getVehicle() instanceof PlayerEntity player) {
            float yaw = player.getHeadYaw();
            this.setYaw(yaw);
            this.bodyYaw = yaw;
            this.headYaw = yaw;
            this.prevYaw = yaw;
            this.prevBodyYaw = yaw;
            this.prevHeadYaw = yaw;
        }
    }

    // ---------------------------------------------------------------- agarrarse, morder y drenar

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient() || !this.isAlive()) return;

        Entity vehicle = this.getVehicle();
        if (vehicle instanceof PlayerEntity player) {
            // Si quien la lleva muere o pasa a espectador, se suelta.
            if (!player.isAlive() || player.isSpectator()) {
                this.attachedTo = null;
                this.drainTimer = 0;
                this.stopRiding();
                return;
            }
            if (this.getTarget() != null) this.setTarget(null);
            this.getNavigation().stop();

            this.drainTimer++;
            if (this.drainTimer % DRAIN_INTERVAL == 0) {
                this.triggerAnim("attack_controller", "bite");
                if (player.damage(this.getDamageSources().magic(), DRAIN_DAMAGE)) {
                    this.heal(DRAIN_HEAL);
                }
            }
        } else if (this.attachedTo != null) {
            // Algo la bajo (agua, teletransporte...): si el jugador sigue ahi, se vuelve a subir.
            PlayerEntity p = this.getWorld().getPlayerByUuid(this.attachedTo);
            if (p != null && p.isAlive() && !p.isSpectator() && !carriesOne(p)) {
                if (this.startRiding(p, true)) syncRider(p);
            } else {
                this.attachedTo = null;
                this.drainTimer = 0;
            }
        } else {
            LivingEntity target = this.getTarget();
            if (target instanceof PlayerEntity p) {
                tryAttach(p);
            }
        }
    }

    // ---------------------------------------------------------------- dano recibido

    @Override
    public boolean damage(DamageSource source, float amount) {
        // Quien la lleva en la cabeza no se la puede quitar: necesita ayuda de otra persona.
        Entity vehicle = this.getVehicle();
        if (vehicle != null && source.getAttacker() == vehicle) {
            return false;
        }
        // Montada en la cabeza en una cueva baja queda dentro del techo: que no se asfixie.
        if (vehicle != null && source.isOf(DamageTypes.IN_WALL)) {
            return false;
        }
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
        return SoundEvents.ENTITY_SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_SILVERFISH_DEATH;
    }

    // ---------------------------------------------------------------- animaciones

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, state -> {
            if (this.isDead()) {
                return state.setAndContinue(DEATH);
            }
            if (this.hasVehicle()) {
                return state.setAndContinue(CLING);
            }
            return state.setAndContinue(state.isMoving() || this.limbAnimator.getSpeed() > 0.02F ? WALK : IDLE);
        }));
        controllers.add(new AnimationController<>(this, "attack_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("leap", LEAP)
                .triggerableAnim("bite", BITE));
        controllers.add(new AnimationController<>(this, "hurt_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("hurt", HURT));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
