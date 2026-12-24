package com.quiu.entity;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.goal.WanderAroundGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import com.quiu.QuiuMod;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * PLUMOSAURIO: dinosaurio enorme, lento y pasivo. No persigue ni ataca,
 * pero hace dano fuerte si tocas su hitbox.
 */
public class PlumosaurioEntity extends PathAwareEntity implements GeoEntity {
    /** Vida: con espada de diamante/netherite + Filo V + Aspecto igneo II, cae al 8vo golpe. */
    public static final double MAX_HEALTH = 82.0;
    /** Dano por contacto (sin armadura). Con diamante completo y Proteccion III queda en ~4 corazones. */
    public static final float CONTACT_DAMAGE = 30.0F;
    /** Ticks entre golpes de contacto (20 = 1 segundo). */
    private static final int CONTACT_COOLDOWN = 30;
    /** Ticks que dura la animacion de muerte antes de desaparecer. */
    private static final int DEATH_TICKS = 45;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.plumosaurio.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.plumosaurio.walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("animation.plumosaurio.attack");
    private static final RawAnimation DEATH = RawAnimation.begin().then("animation.plumosaurio.death", Animation.LoopType.HOLD_ON_LAST_FRAME);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int contactCooldown = 0;
    /** Frutas solaria comidas desde la ultima basura (suelta 1 basura cada 5). */
    private static final int FRUITS_PER_WASTE = 5;
    private int fruitsEaten = 0;

    public PlumosaurioEntity(EntityType<? extends PlumosaurioEntity> type, World world) {
        super(type, world);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, MAX_HEALTH)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.16)          // lento
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.9)     // pesado
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 16.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 2.5);
    }

    @Override
    protected void initGoals() {
        // Pasivo: solo deambula y mira. Sin objetivos de ataque.
        this.goalSelector.add(1, new SwimGoal(this));
        this.goalSelector.add(2, new WanderAroundGoal(this, 1.0, 40));
        this.goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 10.0F));
        this.goalSelector.add(4, new LookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient() || !this.isAlive()) return;

        if (this.contactCooldown > 0) {
            this.contactCooldown--;
            return;
        }
        // Dano por contacto: solo si un jugador toca su hitbox.
        Box box = this.getBoundingBox().expand(0.1);
        List<PlayerEntity> touching = this.getWorld().getEntitiesByClass(PlayerEntity.class, box,
                p -> p.isAlive() && !p.isSpectator());
        boolean hit = false;
        for (PlayerEntity p : touching) {
            if (p.damage(this.getDamageSources().mobAttack(this), CONTACT_DAMAGE)) {
                hit = true;
            }
        }
        if (hit) {
            this.contactCooldown = CONTACT_COOLDOWN;
            this.triggerAnim("attack_controller", "attack");
        }
    }

    /** Alimentar con Fruta solaria: la consume, cura al plumosaurio y suelta corazones. */
    @Override
    public ActionResult interactMob(PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (stack.isOf(QuiuMod.FRUTA_SOLARIA) && this.isAlive()) {
            if (!this.getWorld().isClient()) {
                this.heal(10.0F);
                if (!player.getAbilities().creativeMode) {
                    stack.decrement(1);
                }
                this.playSound(SoundEvents.ENTITY_GENERIC_EAT, 1.0F, 0.6F);
                this.fruitsEaten++;
                if (this.fruitsEaten >= FRUITS_PER_WASTE) {
                    this.fruitsEaten = 0;
                    this.dropStack(new ItemStack(QuiuMod.BASURA_PLUMOSAURIO));
                }
                if (this.getWorld() instanceof ServerWorld sw) {
                    sw.spawnParticles(ParticleTypes.HEART, this.getX(), this.getY() + this.getHeight() * 0.8, this.getZ(),
                            7, 1.0, 0.8, 1.0, 0.02);
                }
            }
            return ActionResult.success(this.getWorld().isClient());
        }
        return super.interactMob(player, hand);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("FruitsEaten", this.fruitsEaten);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.fruitsEaten = nbt.getInt("FruitsEaten");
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

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.ENTITY_IRON_GOLEM_STEP, 1.0F, 0.5F);
    }

    /** Voz grave por ser enorme. */
    public float getSoundPitch() {
        return 0.6F;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (this.isDead()) {
                return state.setAndContinue(DEATH);
            }
            return state.setAndContinue((state.isMoving() || this.getVelocity().horizontalLengthSquared() > 1.0E-3) ? WALK : IDLE);
        }));
        controllers.add(new AnimationController<>(this, "attack_controller", 0, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
