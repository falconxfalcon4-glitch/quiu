package com.quiu.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.world.World;

/** Raptor verde: rapido y agil, poca vida. Agresivo. */
public class VelociraptorVerdeEntity extends RaptorEntity {
    public VelociraptorVerdeEntity(EntityType<? extends VelociraptorVerdeEntity> type, World world) {
        super(type, world, "animation.velociraptor_verde");
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 24.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.34)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0);
    }
}
