package com.quiu.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.world.World;

/**
 * Reptisaurio salvaje: camina en 2 patas, agresivo, ataque cuerpo a cuerpo con el
 * mismo ritmo que un zombie (MeleeAttackGoal de RaptorEntity, 20 ticks).
 */
public class ReptisaurioSalvajeEntity extends RaptorEntity {
    /**
     * Dano crudo 25: con armadura de diamante completa + Proteccion IV en las 4 piezas
     * (dificultad Normal) llega a ~4 = 2 corazones. Cambia este numero para ajustar.
     */
    public static final double ATTACK_DAMAGE = 25.0;
    /**
     * Vida 50: un espadazo de diamante con Filo III hace 9 (7 + 2), asi que aguanta 5 golpes
     * (45 + algo de fuego) y muere al 6to. Cambia este numero para ajustar.
     */
    public static final double MAX_HEALTH = 50.0;

    public ReptisaurioSalvajeEntity(EntityType<? extends ReptisaurioSalvajeEntity> type, World world) {
        super(type, world, "animation.reptisaurio_salvaje");
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, MAX_HEALTH)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.26)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, ATTACK_DAMAGE)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 0.4)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 24.0)
                .add(EntityAttributes.GENERIC_STEP_HEIGHT, 1.0);
    }
}
