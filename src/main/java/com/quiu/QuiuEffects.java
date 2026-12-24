package com.quiu;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/** Efectos propios de Quiu. */
public final class QuiuEffects {
    private QuiuEffects() {}

    /** Antibiotico: lo da la mascara anti esporas mientras esta puesta. */
    public static final RegistryEntry<StatusEffect> ANTIBIOTICO = Registry.registerReference(Registries.STATUS_EFFECT,
            QuiuMod.id("antibiotico"), new StatusEffect(StatusEffectCategory.BENEFICIAL, 0x3AEB96) {});

    /** Cada tick: con la mascara puesta hay efecto infinito; sin ella se quita. */
    public static void tick(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            boolean puesta = player.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD).isOf(QuiuArmor.MASCARA);
            StatusEffectInstance actual = player.getStatusEffect(ANTIBIOTICO);
            if (puesta) {
                if (actual == null || !actual.isInfinite()) {
                    player.addStatusEffect(new StatusEffectInstance(ANTIBIOTICO,
                            StatusEffectInstance.INFINITE, 0, false, false, true));
                }
            } else if (actual != null && actual.isInfinite()) {
                player.removeStatusEffect(ANTIBIOTICO);
            }
        }
    }
}
