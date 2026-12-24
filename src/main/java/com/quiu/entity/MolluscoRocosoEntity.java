package com.quiu.entity;

import java.util.EnumSet;
import java.util.UUID;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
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
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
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
 * Molusco rocoso: bicho lento de las cuevas con una corona de rocas en el lomo.
 *
 * - Ataca directamente a quien se le acerque (AGGRO_DISTANCE).
 * - Si te alejas demasiado (BURROW_DISTANCE) se ENTIERRA (animacion burrow), se vuelve invisible e
 *   intocable y te ACECHA por debajo del suelo (sale polvo/particulas del bloque donde esta) hasta
 *   que llega a ti; entonces SALE (animacion emerge) y vuelve a atacar.
 * - Si pierdes al molusco por mas de STALK_MAX_DISTANCE bloques, se rinde y sale donde esta.
 * - Aparece en cuevas del Overworld y en las cuevas del Centro Quiu.
 *
 * Animaciones (animation.molusco_rocoso.*): idle, walk, attack, hurt, death, burrow, underground, emerge.
 */
public class MolluscoRocosoEntity extends HostileEntity implements GeoEntity {
    public static final double MAX_HEALTH = 40.0;
    public static final double ATTACK_DAMAGE = 6.0;          // 3 corazones (sin armadura)
    /** A que distancia te "siente" y te ataca. */
    public static final double AGGRO_DISTANCE = 9.0;
    /** Si el objetivo se aleja mas que esto, se entierra. */
    public static final double BURROW_DISTANCE = 14.0;
    /** Mas lejos que esto deja de acechar. */
    public static final double STALK_MAX_DISTANCE = 48.0;
    /** Velocidad bajo tierra (bloques/tick; 0.14 = 2.8 bloques/s). */
    public static final double BURROW_SPEED = 0.14;
    /** Cuando esta a esta distancia horizontal del objetivo, sale. */
    public static final double EMERGE_DISTANCE = 2.2;
    public static final int BURROW_TICKS = 28;               // animacion burrow (1.4 s)
    public static final int EMERGE_TICKS = 24;               // animacion emerge (1.2 s)
    public static final int ATTACK_ANIM_TICKS = 30;          // animacion attack (1.5 s)
    public static final int ATTACK_HIT_TICK = 17;            // tick del golpe
    public static final int ATTACK_COOLDOWN = 30;            // espera entre ataques
    /** Aparece solo por debajo de esta altura (cuevas). */
    public static final int CAVE_MAX_Y = 48;
    private static final int DEATH_TICKS = 40;

    public static final int STATE_SURFACE = 0;
    public static final int STATE_BURROWING = 1;
    public static final int STATE_BURROWED = 2;
    public static final int STATE_EMERGING = 3;

    private static final TrackedData<Integer> STATE =
            DataTracker.registerData(MolluscoRocosoEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.molusco_rocoso.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.molusco_rocoso.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.molusco_rocoso.attack");
    private static final RawAnimation HURT = RawAnimation.begin().thenPlay("animation.molusco_rocoso.hurt");
    private static final RawAnimation DEATH = RawAnimation.begin().then("animation.molusco_rocoso.death", Animation.LoopType.HOLD_ON_LAST_FRAME);
    private static final RawAnimation BURROW = RawAnimation.begin().then("animation.molusco_rocoso.burrow", Animation.LoopType.HOLD_ON_LAST_FRAME);
    private static final RawAnimation UNDERGROUND = RawAnimation.begin().thenLoop("animation.molusco_rocoso.underground");
    private static final RawAnimation EMERGE = RawAnimation.begin().thenPlay("animation.molusco_rocoso.emerge");

    /** Jugador al que acecha (se acuerda aunque se aleje). */
    private UUID stalked = null;
    private int stateTicks = 0;
    private boolean relocatePending = false;

    public MolluscoRocosoEntity(EntityType<? extends MolluscoRocosoEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, MAX_HEALTH)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.10)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, ATTACK_DAMAGE)
                .add(EntityAttributes.GENERIC_ARMOR, 6.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.5)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0);
    }

    /** Cuevas: bajo tierra (poca luz del cielo), poca luz de bloque, no en el agua. Sirve para Overworld y Quiu. */
    public static boolean canSpawnInCave(EntityType<? extends MobEntity> type, WorldAccess world,
                                         SpawnReason reason, BlockPos pos, Random random) {
        return world.getDifficulty() != Difficulty.PEACEFUL
                && pos.getY() < CAVE_MAX_Y
                && world.getLightLevel(LightType.SKY, pos) < 4
                && world.getLightLevel(LightType.BLOCK, pos) <= 7
                && world.getFluidState(pos).isEmpty()
                && MobEntity.canMobSpawn(type, world, reason, pos, random);
    }

    // ---------------------------------------------------------------- estado (sincronizado)

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(STATE, STATE_SURFACE);
    }

    public int getBurrowState() {
        return this.dataTracker.get(STATE);
    }

    private void setBurrowState(int state) {
        this.dataTracker.set(STATE, state);
        this.stateTicks = 0;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.getBurrowState() != STATE_SURFACE;
    }

    @Override
    public boolean isPushable() {
        return this.getBurrowState() == STATE_SURFACE && super.isPushable();
    }

    @Override
    public boolean isAttackable() {
        return this.getBurrowState() != STATE_BURROWED && super.isAttackable();
    }

    // ---------------------------------------------------------------- IA en superficie

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new SwimGoal(this));
        this.goalSelector.add(2, new SlowAttackGoal(this));
        this.goalSelector.add(4, new WanderAroundFarGoal(this, 0.6));
        this.goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(6, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new NearbyPlayerGoal(this));
    }

    /** Elige jugador solo si esta cerca y el molusco esta en superficie. */
    private static class NearbyPlayerGoal extends ActiveTargetGoal<PlayerEntity> {
        private final MolluscoRocosoEntity mob;

        NearbyPlayerGoal(MolluscoRocosoEntity mob) {
            super(mob, PlayerEntity.class, 1, true, false,
                    p -> mob.squaredDistanceTo(p) <= AGGRO_DISTANCE * AGGRO_DISTANCE);
            this.mob = mob;
        }

        @Override
        public boolean canStart() {
            return mob.getBurrowState() == STATE_SURFACE && super.canStart();
        }
    }

    /** Ataque lento: carga el golpe (animacion attack) y estrella las patas delanteras. */
    private static class SlowAttackGoal extends Goal {
        private final MolluscoRocosoEntity mob;
        private int cooldown = 0;
        private int windup = -1;

        SlowAttackGoal(MolluscoRocosoEntity mob) {
            this.mob = mob;
            this.setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            LivingEntity t = mob.getTarget();
            return mob.getBurrowState() == STATE_SURFACE && t != null && t.isAlive();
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
            return mob.getBoundingBox().expand(0.9 + extra, 0.3, 0.9 + extra).intersects(t.getBoundingBox());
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
            } else {
                mob.getNavigation().startMovingTo(t, 1.0);
            }
        }
    }

    // ---------------------------------------------------------------- enterrarse, acechar, salir

    private static boolean isValidPrey(PlayerEntity p) {
        return p != null && p.isAlive() && !p.isCreative() && !p.isSpectator();
    }

    private PlayerEntity getStalked() {
        if (this.stalked == null) return null;
        PlayerEntity p = this.getWorld().getPlayerByUuid(this.stalked);
        if (!isValidPrey(p)) {
            this.stalked = null;
            return null;
        }
        return p;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient() || !this.isAlive()) return;

        switch (this.getBurrowState()) {
            case STATE_SURFACE -> tickSurface();
            case STATE_BURROWING -> {
                this.stateTicks++;
                this.getNavigation().stop();
                if (this.stateTicks >= BURROW_TICKS) enterBurrowed();
            }
            case STATE_BURROWED -> tickBurrowed();
            case STATE_EMERGING -> tickEmerging();
            default -> { }
        }
    }

    private void tickSurface() {
        LivingEntity t = this.getTarget();
        if (t instanceof PlayerEntity p && isValidPrey(p)) {
            this.stalked = p.getUuid();
        }
        PlayerEntity prey = getStalked();
        if (prey == null) return;

        double d2 = this.squaredDistanceTo(prey);
        if (d2 > STALK_MAX_DISTANCE * STALK_MAX_DISTANCE) {
            this.stalked = null;
        } else if (d2 > BURROW_DISTANCE * BURROW_DISTANCE
                && this.isOnGround()
                && !this.isTouchingWater()
                && !this.getWorld().getBlockState(this.getBlockPos().down()).isAir()) {
            startBurrow();
        }
    }

    private void startBurrow() {
        this.getNavigation().stop();
        this.setTarget(null);
        setBurrowState(STATE_BURROWING);
        this.playSound(SoundEvents.BLOCK_GRAVEL_BREAK, 1.2F, 0.6F);
    }

    private void enterBurrowed() {
        setBurrowState(STATE_BURROWED);
        this.setInvisible(true);
        this.noClip = true;
        this.setNoGravity(true);
        this.setVelocity(Vec3d.ZERO);
    }

    private void tickBurrowed() {
        this.stateTicks++;
        PlayerEntity prey = getStalked();
        if (prey == null || this.squaredDistanceTo(prey) > STALK_MAX_DISTANCE * STALK_MAX_DISTANCE) {
            this.stalked = null;
            startEmerge(this.getPos());
            return;
        }

        double dx = prey.getX() - this.getX();
        double dz = prey.getZ() - this.getZ();
        double dy = prey.getY() - this.getY();
        double hd = Math.sqrt(dx * dx + dz * dz);

        if (hd <= EMERGE_DISTANCE && Math.abs(dy) <= 4.0) {
            startEmerge(prey.getPos());
            return;
        }

        if (hd > 1.0E-4) {
            double step = Math.min(BURROW_SPEED, hd);
            double ny = this.getY() + MathHelper.clamp(dy, -0.25, 0.25);
            this.setPosition(this.getX() + dx / hd * step, ny, this.getZ() + dz / hd * step);
            float yaw = (float) (MathHelper.atan2(dz, dx) * 57.2957763671875) - 90.0F;
            this.setYaw(yaw);
            this.bodyYaw = yaw;
            this.headYaw = yaw;
        }
        this.setVelocity(Vec3d.ZERO);

        // Rastro de tierra/piedra del suelo: asi sabes por donde viene.
        if (this.getWorld() instanceof ServerWorld sw) {
            if (this.stateTicks % 3 == 0) {
                BlockState below = sw.getBlockState(this.getBlockPos().down());
                if (below.isAir()) below = Blocks.STONE.getDefaultState();
                sw.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, below),
                        this.getX(), this.getY() + 0.1, this.getZ(), 6, 0.45, 0.05, 0.45, 0.04);
            }
            if (this.stateTicks % 12 == 0) {
                sw.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BLOCK_GRAVEL_STEP, SoundCategory.HOSTILE, 0.9F, 0.7F);
            }
        }
    }

    private void startEmerge(Vec3d around) {
        Vec3d p = findEmergePos(around);
        this.refreshPositionAndAngles(p.x, p.y, p.z, this.getYaw(), 0.0F);
        this.setVelocity(Vec3d.ZERO);
        setBurrowState(STATE_EMERGING);
        this.setInvisible(false);
        this.noClip = true;
        this.setNoGravity(true);
        this.playSound(SoundEvents.BLOCK_GRAVEL_BREAK, 1.4F, 0.5F);
        if (this.getWorld() instanceof ServerWorld sw) {
            BlockState below = sw.getBlockState(BlockPos.ofFloored(p.x, p.y - 0.5, p.z));
            if (below.isAir()) below = Blocks.STONE.getDefaultState();
            sw.spawnParticles(new BlockStateParticleEffect(ParticleTypes.BLOCK, below),
                    p.x, p.y + 0.2, p.z, 40, 0.8, 0.2, 0.8, 0.1);
        }
    }

    private void tickEmerging() {
        if (this.relocatePending) {
            this.relocatePending = false;
            Vec3d p = findEmergePos(this.getPos());
            this.refreshPositionAndAngles(p.x, p.y, p.z, this.getYaw(), 0.0F);
        }
        this.stateTicks++;
        this.setVelocity(Vec3d.ZERO);
        if (this.stateTicks >= EMERGE_TICKS) {
            this.noClip = false;
            this.setNoGravity(false);
            setBurrowState(STATE_SURFACE);
            PlayerEntity prey = getStalked();
            if (prey != null) {
                this.setTarget(prey);
            }
        }
    }

    /** Busca un hueco libre (con suelo debajo) cerca de 'around' para salir sin quedar dentro de la roca. */
    private Vec3d findEmergePos(Vec3d around) {
        Vec3d firstFree = null;
        for (int r = 0; r <= 2; r++) {
            for (int dy = 0; dy <= 3; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        double x = around.x + dx;
                        double y = around.y + dy;
                        double z = around.z + dz;
                        Box box = this.getDimensions(this.getPose()).getBoxAt(x, y, z);
                        if (!this.getWorld().isSpaceEmpty(this, box)) continue;
                        if (firstFree == null) firstFree = new Vec3d(x, y, z);
                        if (!this.getWorld().isSpaceEmpty(this, box.offset(0, -0.6, 0))) {
                            return new Vec3d(x, y, z);
                        }
                    }
                }
            }
        }
        return firstFree != null ? firstFree : around;
    }

    // ---------------------------------------------------------------- dano

    @Override
    public boolean damage(DamageSource source, float amount) {
        // Bajo tierra es intocable (salvo /kill y vacio).
        if (this.getBurrowState() == STATE_BURROWED && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hit = super.damage(source, amount);
        if (hit && !this.getWorld().isClient() && this.isAlive()) {
            if (source.getAttacker() instanceof PlayerEntity p && isValidPrey(p)) {
                this.stalked = p.getUuid();
            }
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

    // ---------------------------------------------------------------- guardado

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("BurrowState", this.getBurrowState());
        if (this.stalked != null) nbt.putUuid("Stalked", this.stalked);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.containsUuid("Stalked")) this.stalked = nbt.getUuid("Stalked");
        int s = nbt.getInt("BurrowState");
        if (s != STATE_SURFACE) {
            // Al cargar el mundo no la dejamos dentro de la roca: sale en un hueco libre.
            this.dataTracker.set(STATE, STATE_EMERGING);
            this.stateTicks = 0;
            this.relocatePending = true;
            this.noClip = true;
            this.setNoGravity(true);
            this.setInvisible(false);
        }
    }

    // ---------------------------------------------------------------- sonidos

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_TURTLE_AMBIENT_LAND;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLOCK_STONE_BREAK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BLOCK_DEEPSLATE_BREAK;
    }

    // ---------------------------------------------------------------- animaciones

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 4, state -> {
            if (this.isDead()) {
                return state.setAndContinue(DEATH);
            }
            switch (this.getBurrowState()) {
                case STATE_BURROWING:
                    return state.setAndContinue(BURROW);
                case STATE_BURROWED:
                    return state.setAndContinue(UNDERGROUND);
                case STATE_EMERGING:
                    return state.setAndContinue(EMERGE);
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
