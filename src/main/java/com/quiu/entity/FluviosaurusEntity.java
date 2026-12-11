package com.quiu.entity;

import java.util.EnumSet;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.pathing.AmphibiousSwimNavigation;
import net.minecraft.entity.ai.pathing.EntityNavigation;
import net.minecraft.entity.ai.pathing.PathNodeType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameRules;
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
 * Fluviosaurus: criatura semiacuatica larga y plana de los rios y las cuevas altas de Quiu.
 *
 * - Semiacuatica: nada (animacion swim) y camina/se arrastra (walk); no se ahoga ni sufre en tierra.
 * - Agresiva: ataca a quien se le acerque (AGGRO_DISTANCE) o la golpee. Muerde (animacion attack).
 * - ROMPE BLOQUES a su paso: cuando persigue a alguien y algo le tapa el camino, embiste (animacion
 *   smash) y rompe un tunel de 3 de ancho x 2 de alto delante de ella. Respeta la regla mobGriefing.
 *   No rompe bloques muy duros (MAX_BREAK_HARDNESS), bedrock ni bloques con inventario/entidad.
 * - Aparece en el agua (rios/lagos) y en cuevas altas de los biomas de Quiu.
 *
 * Animaciones (animation.fluviosaurus.*): idle, walk, swim, attack, smash, hurt, death.
 */
public class FluviosaurusEntity extends HostileEntity implements GeoEntity {
    public static final double MAX_HEALTH = 30.0;
    public static final double ATTACK_DAMAGE = 6.0;          // 3 corazones (sin armadura)
    public static final double AGGRO_DISTANCE = 12.0;
    public static final int ATTACK_ANIM_TICKS = 24;          // animacion attack (1.2 s)
    public static final int ATTACK_HIT_TICK = 11;            // la mordida cae a los 0.55 s
    public static final int ATTACK_COOLDOWN = 16;
    /** Bloques mas duros que esto no los rompe (piedra 1.5, mena 3.0, deepslate 3.0, obsidiana 50). */
    public static final float MAX_BREAK_HARDNESS = 3.5F;
    public static final int SMASH_COOLDOWN = 14;             // ticks entre embestidas
    public static final int MAX_BLOCKS_PER_SMASH = 12;
    /** Cuevas altas: entre estas alturas y bajo tierra (poca luz del cielo). */
    public static final int HIGH_CAVE_MIN_Y = 30;
    public static final int HIGH_CAVE_MAX_Y = 90;
    private static final int DEATH_TICKS = 40;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.fluviosaurus.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.fluviosaurus.walk");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("animation.fluviosaurus.swim");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.fluviosaurus.attack");
    private static final RawAnimation SMASH = RawAnimation.begin().thenPlay("animation.fluviosaurus.smash");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.fluviosaurus.hurt");
    private static final RawAnimation DEATH = RawAnimation.begin().then("animation.fluviosaurus.death", Animation.LoopType.HOLD_ON_LAST_FRAME);

    private int smashCooldown = 0;

    public FluviosaurusEntity(EntityType<? extends FluviosaurusEntity> type, World world) {
        super(type, world);
        this.setPathfindingPenalty(PathNodeType.WATER, 0.0F);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, MAX_HEALTH)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.22)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, ATTACK_DAMAGE)
                .add(EntityAttributes.GENERIC_ARMOR, 2.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.4)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0);
    }

    /** Agua (rios/lagos) o cueva alta (bajo tierra, entre HIGH_CAVE_MIN_Y y HIGH_CAVE_MAX_Y). */
    public static boolean canSpawnHere(EntityType<? extends MobEntity> type, WorldAccess world,
                                       SpawnReason reason, BlockPos pos, Random random) {
        if (world.getDifficulty() == Difficulty.PEACEFUL) return false;
        if (world.getFluidState(pos).isIn(FluidTags.WATER)) return true;
        return pos.getY() >= HIGH_CAVE_MIN_Y && pos.getY() <= HIGH_CAVE_MAX_Y
                && world.getLightLevel(LightType.SKY, pos) < 4
                && world.getLightLevel(LightType.BLOCK, pos) <= 7
                && MobEntity.canMobSpawn(type, world, reason, pos, random);
    }

    // ---------------------------------------------------------------- semiacuatica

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
            this.updateVelocity(this.getMovementSpeed() * 0.25F, movementInput);
            this.move(MovementType.SELF, this.getVelocity());
            this.setVelocity(this.getVelocity().multiply(0.9));
        } else {
            super.travel(movementInput);
        }
    }

    // ---------------------------------------------------------------- IA

    @Override
    protected void initGoals() {
        this.goalSelector.add(2, new BiteGoal(this));
        this.goalSelector.add(4, new WanderAroundFarGoal(this, 0.8));
        this.goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(6, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, 1, true, false,
                p -> this.squaredDistanceTo(p) <= AGGRO_DISTANCE * AGGRO_DISTANCE));
    }

    /** Persigue y muerde. Si no hay camino (pared de por medio), avanza en linea recta: asi choca y rompe. */
    private static class BiteGoal extends Goal {
        private final FluviosaurusEntity mob;
        private int cooldown = 0;
        private int windup = -1;

        BiteGoal(FluviosaurusEntity mob) {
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
            // El modelo es largo: la cabeza llega mas lejos que la hitbox.
            return mob.getBoundingBox().expand(1.6 + extra, 0.5, 1.6 + extra).intersects(t.getBoundingBox());
        }

        @Override
        public void tick() {
            LivingEntity t = mob.getTarget();
            if (t == null) return;
            mob.getLookControl().lookAt(t, 40.0F, 40.0F);
            if (cooldown > 0) cooldown--;

            if (windup >= 0) {
                windup++;
                if (windup == ATTACK_HIT_TICK && inReach(t, 0.5)) {
                    mob.tryAttack(t);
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
            } else if (!mob.getNavigation().startMovingTo(t, 1.2)) {
                // Sin camino: va derecho hacia el objetivo (choca con lo que haya y lo rompe).
                mob.getMoveControl().moveTo(t.getX(), t.getY(), t.getZ(), 1.2);
            }
        }
    }

    // ---------------------------------------------------------------- romper bloques

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient() || !this.isAlive()) return;
        if (this.smashCooldown > 0) this.smashCooldown--;
        if (this.smashCooldown <= 0 && this.getTarget() != null && this.horizontalCollision) {
            if (smashAhead()) {
                this.smashCooldown = SMASH_COOLDOWN;
            }
        }
    }

    /** Rompe un tunel de 3 de ancho x 2 de alto, hasta 2 bloques por delante. Devuelve true si rompio algo. */
    private boolean smashAhead() {
        if (!(this.getWorld() instanceof ServerWorld world)) return false;
        if (!world.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING)) return false;

        Vec3d dir = Vec3d.fromPolar(0.0F, this.getYaw()).normalize();
        double sx = -dir.z; // lateral
        double sz = dir.x;
        int broken = 0;
        for (int ahead = 1; ahead <= 2 && broken < MAX_BLOCKS_PER_SMASH; ahead++) {
            for (int side = -1; side <= 1; side++) {
                for (int up = 0; up <= 1; up++) {
                    BlockPos pos = BlockPos.ofFloored(
                            this.getX() + dir.x * (ahead + 0.5) + sx * side,
                            this.getY() + up + 0.1,
                            this.getZ() + dir.z * (ahead + 0.5) + sz * side);
                    BlockState state = world.getBlockState(pos);
                    if (!canBreak(world, pos, state)) continue;
                    if (world.breakBlock(pos, true, this)) {
                        broken++;
                        if (broken >= MAX_BLOCKS_PER_SMASH) break;
                    }
                }
            }
        }
        if (broken > 0) {
            this.triggerAnim("smash_controller", "smash");
            return true;
        }
        return false;
    }

    private static boolean canBreak(ServerWorld world, BlockPos pos, BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (state.hasBlockEntity() || state.isIn(BlockTags.WITHER_IMMUNE)) return false;
        float hardness = state.getHardness(world, pos);
        return hardness >= 0.0F && hardness <= MAX_BREAK_HARDNESS;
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
        controllers.add(new AnimationController<>(this, "movement", 6, state -> {
            if (this.isDead()) {
                return state.setAndContinue(DEATH);
            }
            if (state.isMoving()) {
                return state.setAndContinue(this.isTouchingWater() ? SWIM : WALK);
            }
            return state.setAndContinue(IDLE);
        }));
        controllers.add(new AnimationController<>(this, "attack_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK));
        controllers.add(new AnimationController<>(this, "smash_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("smash", SMASH));
        controllers.add(new AnimationController<>(this, "hurt_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("hurt", HURT));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
