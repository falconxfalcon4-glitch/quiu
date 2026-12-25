package com.quiu;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Heightmap;

/** Hace aparecer mas dinosaurios cerca de los jugadores de Quiu, respetando los topes. */
public final class QuiuSpawner {
    private QuiuSpawner() {}

    private static final int CADA_TICKS = 100;

    public static void tick(MinecraftServer server) {
        if (server.getTicks() % CADA_TICKS != 0) return;
        ServerWorld world = server.getWorld(QuiuMod.QUIU_WORLD);
        if (world == null || world.getDifficulty() == Difficulty.PEACEFUL) return;
        for (ServerPlayerEntity jugador : world.getPlayers()) {
            if (jugador.isSpectator()) continue;
            Random random = world.getRandom();
            EntityType<?> tipo = elegir(random.nextInt(100));
            if (!QuiuSpawnLimit.hayLugar(world, tipo)) continue;
            double angulo = random.nextDouble() * Math.PI * 2;
            int distancia = 28 + random.nextInt(30);
            int x = jugador.getBlockX() + (int) (Math.cos(angulo) * distancia);
            int z = jugador.getBlockZ() + (int) (Math.sin(angulo) * distancia);
            if (!world.isChunkLoaded(x >> 4, z >> 4)) continue;
            int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (!world.getFluidState(pos.down()).isEmpty()
                    || !world.isSpaceEmpty(tipo.getSpawnBox(x + 0.5, y, z + 0.5))) continue;
            tipo.spawn(world, pos, SpawnReason.NATURAL);
        }
    }

    private static EntityType<?> elegir(int n) {
        if (n < 30) return QuiuMod.VELOCIRAPTOR_VERDE;
        if (n < 50) return QuiuMod.PLUMOSAURIO;
        if (n < 68) return QuiuMod.DINO_NARANJA;
        if (n < 83) return QuiuMod.DACTYLO_BEBE;
        if (n < 93) return QuiuMod.REPTISAURIO_SALVAJE;
        return QuiuMod.GIGANTOCERATOPS;
    }
}
