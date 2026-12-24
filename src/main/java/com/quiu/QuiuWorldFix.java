package com.quiu;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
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
    public static boolean[] fillOcean(WorldChunk chunk) {
        boolean[] filled = new boolean[256];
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
                filled[dx * 16 + dz] = true;
            }
        }
        return filled;
    }

    /**
     * Arboles sobre la tierra que antes era oceano (los de los biomas no llegan ahi porque
     * el relleno ocurre despues de generar). Pocos y separados, de 4 formas distintas.
     */
    public static void trees(WorldChunk chunk, boolean[] filled) {
        ChunkPos cp = chunk.getPos();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int lastLx = -99;
        int lastLz = -99;
        for (int i = 0; i < 2; i++) {
            int hh = hash(cp.x * 7919 + i * 131, cp.z * 104729 - i * 977);
            if (((hh >>> 12) & 15) >= 10) continue;                 // ~60% de intentos
            int lx = 4 + ((hh >>> 3) & 7);                           // 4..11: el arbol cabe en el chunk
            int lz = 4 + ((hh >>> 7) & 7);
            if (Math.abs(lx - lastLx) < 7 && Math.abs(lz - lastLz) < 7) continue;
            if (!filled[lx * 16 + lz]) continue;

            int x = cp.getStartX() + lx;
            int z = cp.getStartZ() + lz;
            int ground = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, x, z) - 1;
            pos.set(x, ground, z);
            if (!chunk.getBlockState(pos).isOf(QuiuMod.GRASS) && !chunk.getBlockState(pos).isOf(QuiuMod.RED_DIRT)) continue;

            boolean red = chunk.getBiomeForNoiseGen(x >> 2, ground >> 2, z >> 2).matchesKey(QuiuMod.RED_BIOME)
                    || chunk.getBiomeForNoiseGen(x >> 2, ground >> 2, z >> 2).matchesKey(QuiuMod.YERMO_BIOME);
            BlockState log = (red ? QuiuMod.TREE_B_LOG : QuiuMod.TREE_A_LOG).getDefaultState();
            BlockState leaves = (red ? QuiuMod.TREE_B_LEAVES : QuiuMod.TREE_A_LEAVES).getDefaultState()
                    .with(LeavesBlock.PERSISTENT, true);

            int variant = ((hh >>> 16) & 255) % 4;
            int extra = (hh >>> 24) & 3;
            int h;
            switch (variant) {
                case 0 -> h = 6 + extra;          // pequeno
                case 1 -> h = 10 + extra;         // mediano
                case 2 -> h = 14 + extra;         // alto
                default -> h = 10 + extra;        // torcido
            }
            boolean bent = variant == 3;
            boolean small = variant == 0;

            for (int k = 0; k < h; k++) {
                int ox = (bent && k >= h / 2) ? 1 : 0;
                pos.set(x + ox, ground + 1 + k, z);
                chunk.setBlockState(pos, log, false);
            }
            int topX = x + (bent ? 1 : 0);
            int topY = ground + h;
            int[] radii = {2, 3, 3, 2, 1};
            for (int dy = -2; dy <= 2; dy++) {
                int r = small ? Math.max(1, radii[dy + 2] - 1) : radii[dy + 2];
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (dx * dx + dz * dz > r * r + 1) continue;
                        int px = topX + dx;
                        int pz = z + dz;
                        if (px < cp.getStartX() || px > cp.getEndX() || pz < cp.getStartZ() || pz > cp.getEndZ()) continue;
                        pos.set(px, topY + dy, pz);
                        if (chunk.getBlockState(pos).isAir()) {
                            chunk.setBlockState(pos, leaves, false);
                        }
                    }
                }
            }
            lastLx = lx;
            lastLz = lz;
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

        if (yaProcesado(chunk)) return;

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

    /** El techo es lo ultimo que se construye: si ya esta, el chunk esta completo. */
    public static boolean yaProcesado(WorldChunk chunk) {
        int x = chunk.getPos().getStartX();
        int z = chunk.getPos().getStartZ();
        int y = bottom(x, z);
        ChunkSection s = chunk.getSection(chunk.getSectionIndex(y));
        return s.getBlockState(x & 15, y & 15, z & 15).isOf(QuiuMod.RED_DIRT);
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
