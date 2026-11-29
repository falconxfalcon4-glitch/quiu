package com.quiu;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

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

    /** Devuelve la altura Y del agua (g). Si el charco no existe, lo crea. */
    public static int prepare(ServerWorld w) {
        int t = w.getTopY(Heightmap.Type.WORLD_SURFACE, RX, RZ);
        if (w.getBlockState(new BlockPos(RX, t - 1, RZ)).isOf(QuiuMod.ROPE)) {
            return t - 1 - ROPE_H;
        }

        int g = w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, CX, CZ) - 1;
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
                for (int y = g - 12; y <= topY; y++) {
                    p.set(CX + dx, y, CZ + dz);
                    BlockState s;
                    if (pond) {
                        if (y < g - DEPTH + 1) s = dirt;
                        else if (y <= g) s = water;
                        else s = air;
                    } else {
                        if (y <= g) s = dirt;
                        else if (y == g + 1) s = grass;
                        else s = air;
                    }
                    w.setBlockState(p, s, Block.NOTIFY_LISTENERS);
                }
            }
        }

        BlockState rope = QuiuMod.ROPE.getDefaultState();
        for (int k = -1; k <= 1; k++) {
            for (int y = g + 1; y <= g + ROPE_H && y <= topY; y++) {
                w.setBlockState(new BlockPos(RX, y, RZ + k), rope, Block.NOTIFY_LISTENERS);
            }
        }
        return g;
    }
}
