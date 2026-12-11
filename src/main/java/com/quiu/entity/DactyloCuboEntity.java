package com.quiu.entity;

import com.quiu.net.StainPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Cuadrado morado que lanza el Dactylo bebe. Va recto, sin gravedad. */
public class DactyloCuboEntity extends ProjectileEntity implements GeoEntity {
    /** Dano por cubo (4 = 2 corazones, como una flecha de esqueleto con Poder I). Cambialo aqui. */
    public static final float DAMAGE = 4.0F;
    private static final int MAX_AGE = 120;

    private static final RawAnimation SPIN = RawAnimation.begin().thenLoop("animation.dactylo_cubo.spin");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public DactyloCuboEntity(EntityType<? extends DactyloCuboEntity> type, World world) {
        super(type, world);
        this.setNoGravity(true);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
    }

    @Override
    protected boolean canHit(Entity entity) {
        return super.canHit(entity) && !(entity instanceof DactyloBebeEntity);
    }

    @Override
    public void tick() {
        super.tick();
        HitResult hit = ProjectileUtil.getCollision(this, this::canHit);
        if (hit.getType() != HitResult.Type.MISS) {
            this.hitOrDeflect(hit);
        }
        if (this.isRemoved()) return;

        Vec3d v = this.getVelocity();
        this.setPosition(this.getX() + v.x, this.getY() + v.y, this.getZ() + v.z);

        if (this.getWorld().isClient()) {
            this.getWorld().addParticle(ParticleTypes.WITCH, this.getX(), this.getY() + 0.1, this.getZ(), 0.0, 0.0, 0.0);
        } else if (this.age > MAX_AGE) {
            this.discard();
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult result) {
        super.onEntityHit(result);
        if (this.getWorld().isClient()) return;
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (target == owner) return;
        LivingEntity attacker = owner instanceof LivingEntity le ? le : null;
        DamageSource source = this.getDamageSources().mobProjectile(this, attacker);
        if (target.damage(source, DAMAGE)) {
            if (target instanceof ServerPlayerEntity player) {
                ServerPlayNetworking.send(player, new StainPayload(1));
            }
        }
        this.playSound(SoundEvents.ENTITY_SHULKER_BULLET_HIT, 1.0F, 1.0F);
        this.discard();
    }

    @Override
    protected void onBlockHit(BlockHitResult result) {
        super.onBlockHit(result);
        if (!this.getWorld().isClient()) {
            this.playSound(SoundEvents.ENTITY_SHULKER_BULLET_HIT, 0.6F, 1.2F);
            this.discard();
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "spin", 0, state -> state.setAndContinue(SPIN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
