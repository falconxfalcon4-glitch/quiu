package com.quiu;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.Chunk;

/** Construye (una sola vez) el charco de llegada con sogas en el punto fijo de la dimension. */
public final class QuiuArrival {
    private QuiuArrival() {}

    public static final int CX = 0, CZ = 0;      // centro del charco
    public static final int R = 12;              // radio del agua
    public static final int SHORE = 4;           // ancho de la orilla
    public static final int DEPTH = 6;           // profundidad del agua
    public static final int ROPE_H = 30;         // altura de las sogas
    public static final int RX = CX + R - 3;     // columna de sogas
    public static final int RZ = CZ;

    /**
     * Altura (primer bloque libre sobre el mapa de alturas) FORZANDO la carga del chunk.
     * World.getTopY devuelve el fondo del mundo si el chunk aun no esta cargado, por eso
     * antes aparecias en la bedrock.
     */
    public static int topY(ServerWorld w, Heightmap.Type type, int x, int z) {
        Chunk c = w.getChunk(x >> 4, z >> 4);
        return c.sampleHeightmap(type, x, z) + 1;
    }

    /** Devuelve la altura Y del agua (g). Si el charco no existe, lo crea. */
    public static int prepare(ServerWorld w) {
        int t = topY(w, Heightmap.Type.WORLD_SURFACE, RX, RZ);
        if (w.getBlockState(new BlockPos(RX, t - 1, RZ)).isOf(QuiuMod.ROPE)) {
            return t - 1 - ROPE_H;
        }
        return build(w);
    }

    /** Construye el charco y las sogas en la superficie real. Devuelve g (altura del agua). */
    public static int build(ServerWorld w) {
        // 1) superficie real del centro, ignorando hojas, troncos y aire
        int top = topY(w, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, CX, CZ) - 1;
        BlockPos.Mutable m = new BlockPos.Mutable(CX, top, CZ);
        int y = top;
        while (y > w.getBottomY() + 5) {
            m.setY(y);
            BlockState s = w.getBlockState(m);
            if (s.isAir() || s.isIn(BlockTags.LOGS) || s.isIn(BlockTags.LEAVES)) y--;
            else break;
        }
        // seguro: nunca por debajo del nivel del mar ni tan alto que no quepan las sogas
        int g = Math.max(y, w.getSeaLevel() - 1);
        int maxG = w.getTopY() - ROPE_H - 8;
        if (g > maxG) g = maxG;

        int topY = Math.min(g + ROPE_H + 6, w.getTopY() - 1);
        BlockState water = Blocks.WATER.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();
        BlockState dirt = QuiuMod.DIRT.getDefaultState();
        BlockState grass = QuiuMod.GRASS.getDefaultState();
        BlockPos.Mutable p = new BlockPos.Mutable();
        int outer = R + SHORE;

        for (int dx = -outer; dx <= outer; dx++) {
            for (int dz = -outer; dz <= outer; dz++) {
                int d2 = dx * dx + dz * dz;
                if (d2 > outer * outer) continue;
                boolean pond = d2 <= R * R;
                for (int yy = g - 12; yy <= topY; yy++) {
                    p.set(CX + dx, yy, CZ + dz);
                    BlockState s;
                    if (pond) {
                        if (yy < g - DEPTH + 1) s = dirt;
                        else if (yy <= g) s = water;
                        else s = air;
                    } else {
                        if (yy <= g) s = dirt;
                        else if (yy == g + 1) s = grass;
                        else s = air;
                    }
                    w.setBlockState(p, s, Block.NOTIFY_LISTENERS);
                }
            }
        }

        BlockState rope = QuiuMod.ROPE.getDefaultState();
        for (int k = -1; k <= 1; k++) {
            for (int yy = g + 1; yy <= g + ROPE_H && yy <= topY; yy++) {
                w.setBlockState(new BlockPos(RX, yy, RZ + k), rope, Block.NOTIFY_LISTENERS);
            }
        }
        return g;
    }
}
