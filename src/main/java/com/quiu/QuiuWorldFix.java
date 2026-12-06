package com.quiu;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.noise.SimplexNoiseSampler;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

/**
 * Arreglos de terreno de la dimension Quiu que se aplican al cargar cada chunk:
 * 1) rellena los oceanos con tierra (todo es tierra, sin agua enorme),
 * 2) reparte pasto corto y flores,
 * 3) construye el "cielo" de roca con picos colgando (tierra hueca).
 */
public final class QuiuWorldFix {
    private QuiuWorldFix() {}

    private static final SimplexNoiseSampler NOISE = new SimplexNoiseSampler(Random.create(20260101L));

    /** Ultimo bloque de agua del oceano vanilla (nivel del mar 63). */
    private static final int SEA_TOP = 62;
    /** Altura del punto mas bajo de la capa de techo (sin picos). */
    private static final int CEIL_BASE = 198;
    /** Cuanto cuelgan los picos mas largos hacia abajo. */
    private static final int CEIL_DROP = 45;
    /** Grosor de la capa de techo. */
    private static final int CEIL_THICK = 10;
    /** Ruido sobre el que hay lago (mas alto = menos lagos; 0.2 = cantidad media). */
    private static final double LAKE_THRESHOLD = 0.2;
    /** Profundidad maxima de los lagos. */
    private static final int LAKE_MAX_DEPTH = 8;
    /** Radio alrededor del charco de llegada que no se toca. */
    private static final int EXCLUDE = QuiuArrival.R + 5;

    /** Convierte el fondo de los oceanos en tierra con pasto (ya no hay oceanos). */
    public static void fillOcean(WorldChunk chunk) {
        ChunkPos cp = chunk.getPos();
        BlockState dirt = Blocks.DIRT.getDefaultState();
        BlockState grass = Blocks.GRASS_BLOCK.getDefaultState();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = cp.getStartX() + dx;
                int z = cp.getStartZ() + dz;
                int cx = x - QuiuArrival.CX;
                int cz = z - QuiuArrival.CZ;
                if (cx * cx + cz * cz <= EXCLUDE * EXCLUDE) continue;
                int floor = chunk.sampleHeightmap(Heightmap.Type.OCEAN_FLOOR, x, z) - 1;
                if (floor >= SEA_TOP) continue;
                pos.set(x, SEA_TOP, z);
                if (!chunk.getBlockState(pos).isOf(Blocks.WATER)) continue;

                // zonas de lago: se queda agua, pero poco profunda (maximo LAKE_MAX_DEPTH)
                double n = NOISE.sample(x / 120.0 + 300.0, z / 120.0 - 200.0);
                if (n > LAKE_THRESHOLD) {
                    int depth = Math.max(1, Math.min(LAKE_MAX_DEPTH, 1 + (int) ((n - LAKE_THRESHOLD) * 40)));
                    int bed = SEA_TOP - depth;           // ultimo bloque de tierra bajo el agua
                    for (int y = floor + 1; y <= bed; y++) {
                        pos.set(x, y, z);
                        chunk.setBlockState(pos, dirt, false);
                    }
                    continue;
                }

                for (int y = floor + 1; y <= SEA_TOP; y++) {
                    pos.set(x, y, z);
                    chunk.setBlockState(pos, dirt, false);
                }
                pos.set(x, SEA_TOP + 1, z);
                chunk.setBlockState(pos, grass, false);
            }
        }
    }

    /** Pasto corto y algunas flores sobre el pasto de Quiu (posiciones fijas por coordenadas). */
    public static void decorate(WorldChunk chunk) {
        ChunkPos cp = chunk.getPos();
        BlockState tuft = Blocks.SHORT_GRASS.getDefaultState();
        BlockState[] flowers = {
                Blocks.DANDELION.getDefaultState(), Blocks.POPPY.getDefaultState(),
                Blocks.AZURE_BLUET.getDefaultState(), Blocks.OXEYE_DAISY.getDefaultState()};
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = cp.getStartX() + dx;
                int z = cp.getStartZ() + dz;
                int r = hash(x, z) & 1023;
                if (r >= 230) continue;
                int top = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, x, z) - 1;
                pos.set(x, top, z);
                if (!chunk.getBlockState(pos).isOf(QuiuMod.GRASS)) continue;
                pos.set(x, top + 1, z);
                if (!chunk.getBlockState(pos).isAir()) continue;
                chunk.setBlockState(pos, r < 210 ? tuft : flowers[r % 4], false);
            }
        }
    }

    /**
     * Techo de roca con picos hacia abajo, unos 100 bloques sobre el suelo.
     * Se escribe directo en las secciones (sin tocar mapas de altura ni luz) para que
     * la dimension siga bien iluminada y el spawn/sogas sigan usando la superficie real.
     */
    public static void ceiling(WorldChunk chunk) {
        ChunkPos cp = chunk.getPos();
        int minX = cp.getStartX();
        int minZ = cp.getStartZ();
        BlockState red = QuiuMod.RED_DIRT.getDefaultState();
        BlockState band = Blocks.BROWN_TERRACOTTA.getDefaultState();

        // ya construido? (el primer bloque de la capa es siempre tierra rojiza)
        int b0 = bottom(minX, minZ);
        ChunkSection s0 = chunk.getSection(chunk.getSectionIndex(b0));
        if (s0.getBlockState(minX & 15, b0 & 15, minZ & 15).isOf(QuiuMod.RED_DIRT)) return;

        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = minX + dx;
                int z = minZ + dz;
                int bottom = bottom(x, z);
                for (int y = bottom; y < bottom + CEIL_THICK; y++) {
                    ChunkSection sec = chunk.getSection(chunk.getSectionIndex(y));
                    if (!sec.getBlockState(dx, y & 15, dz).isAir()) continue;
                    sec.setBlockState(dx, y & 15, dz, (y == bottom || y % 4 != 0) ? red : band);
                }
            }
        }
        chunk.setNeedsSaving(true);
    }

    /** Altura (Y) del punto mas bajo del techo en esa columna: picos y valles. */
    private static int bottom(int x, int z) {
        double n1 = NOISE.sample(x / 90.0, z / 90.0) * 0.5 + 0.5;
        double n2 = 1.0 - Math.abs(NOISE.sample(x / 34.0 + 100.0, z / 34.0));   // crestas
        double n3 = NOISE.sample(x / 13.0 - 50.0, z / 13.0) * 0.5 + 0.5;
        double v = 0.40 * n1 + 0.40 * n2 + 0.20 * n3;
        v = Math.max(0.0, Math.min(1.0, v));
        return CEIL_BASE - (int) (CEIL_DROP * Math.pow(v, 1.7));
    }

    private static int hash(int x, int z) {
        long h = x * 3129871L ^ z * 116129781L;
        h = h * h * 42317861L + h * 11L;
        return (int) (h >> 16);
    }
}
