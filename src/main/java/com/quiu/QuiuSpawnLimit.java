package com.quiu;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.world.ServerWorld;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Tope de criaturas del mod cargadas a la vez en la dimension Quiu (no afecta huevos ni comandos). */
public final class QuiuSpawnLimit {
    private QuiuSpawnLimit() {}

    /** Maximo total con 1 jugador, y extra por cada jugador adicional en Quiu. */
    private static final int TOTAL = 40;
    private static final int EXTRA_POR_JUGADOR = 15;

    private static final Map<EntityType<?>, AtomicInteger> CARGADAS = new ConcurrentHashMap<>();

    /** Maximo por especie (ajustable). */
    private static int maximo(EntityType<?> t) {
        if (t == QuiuMod.VELOCIRAPTOR_VERDE) return 10;
        if (t == QuiuMod.DINO_NARANJA || t == QuiuMod.PLUMOSAURIO) return 7;
        if (t == QuiuMod.GIGANTOCERATOPS || t == QuiuMod.FLUVIOSAURUS) return 3;
        return 5;
    }

    private static boolean esDeQuiu(EntityType<?> t) {
        return EntityType.getId(t).getNamespace().equals("quiu") && t != QuiuMod.DACTYLO_CUBO;
    }

    public static void register() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (world.getRegistryKey().equals(QuiuMod.QUIU_WORLD) && esDeQuiu(entity.getType())) {
                CARGADAS.computeIfAbsent(entity.getType(), k -> new AtomicInteger()).incrementAndGet();
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (world.getRegistryKey().equals(QuiuMod.QUIU_WORLD) && esDeQuiu(entity.getType())) {
                AtomicInteger n = CARGADAS.get(entity.getType());
                if (n != null) n.decrementAndGet();
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> CARGADAS.clear());
    }

    public static boolean hayLugar(ServerWorld world, EntityType<?> type) {
        AtomicInteger n = CARGADAS.get(type);
        if (n != null && n.get() >= maximo(type)) return false;
        int total = CARGADAS.values().stream().mapToInt(AtomicInteger::get).sum();
        return total < TOTAL + EXTRA_POR_JUGADOR * (Math.max(1, world.getPlayers().size()) - 1);
    }

    /** Envuelve la regla de aparicion de una criatura y le agrega el tope. */
    public static <T extends MobEntity> SpawnRestriction.SpawnPredicate<T> limitar(SpawnRestriction.SpawnPredicate<T> base) {
        return (type, world, reason, pos, random) -> {
            if ((reason == SpawnReason.NATURAL || reason == SpawnReason.CHUNK_GENERATION)
                    && world.toServerWorld().getRegistryKey().equals(QuiuMod.QUIU_WORLD)) {
                if (!hayLugar(world.toServerWorld(), type)) return false;
            }
            return base.test(type, world, reason, pos, random);
        };
    }
}
