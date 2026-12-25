package com.quiu;

import net.minecraft.block.Block;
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
 * Detalles de la dimension Quiu al cargar cada chunk nuevo: superficie mezclada,
 * plantas, frutas en los arboles y el techo de roca.
 */
public final class QuiuWorldFix {
    private QuiuWorldFix() {}

    private static final SimplexNoiseSampler NOISE = new SimplexNoiseSampler(Random.create(20260101L));

    /** Altura del punto mas bajo de la capa de techo (sin picos). */
    private static final int CEIL_BASE = 198;
    /** Cuanto cuelgan los picos mas largos hacia abajo. */
    private static final int CEIL_DROP = 45;
    /** Grosor de la capa de techo. */
    private static final int CEIL_THICK = 10;
    /** Mezcla de superficie: true = pasto verde de Quiu, false = tierra rojiza. */
    public static boolean verde(int x, int z, boolean zonaRoja) {
        double n = NOISE.sample(x / 48.0, z / 48.0) + ((hash(x, z) & 15) - 7) / 60.0; // bordes difuminados
        return n > (zonaRoja ? -0.05 : -0.55);
    }

    /** Pasto, helechos, flores y matorrales en manchas. */
    public static void decorate(WorldChunk chunk) {
        ChunkPos cp = chunk.getPos();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = cp.getStartX() + dx;
                int z = cp.getStartZ() + dz;
                int h = hash(x, z);
                int r = h & 1023;
                int top = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, x, z) - 1;
                pos.set(x, top, z);
                BlockState suelo = chunk.getBlockState(pos);
                boolean pasto = suelo.isOf(QuiuMod.GRASS);
                if (!pasto && !suelo.isOf(QuiuMod.RED_DIRT)) continue;
                pos.set(x, top + 1, z);
                if (!chunk.getBlockState(pos).isAir()) continue;
                double mancha = NOISE.sample(x / 22.0 + 500.0, z / 22.0);
                Block planta = null;
                if (pasto) {
                    if (mancha > 0.35 && r < 420) planta = QuiuPlantas.HELECHO;
                    else if (mancha < -0.55 && r < 160) planta = QuiuPlantas.FLOR;
                    else if (r < 260) planta = Blocks.SHORT_GRASS;
                    else if (r < 300) planta = Blocks.FERN;
                    else if (r < 308) planta = Blocks.DANDELION;
                } else if (r < 45) {
                    planta = QuiuPlantas.MATORRAL;
                }
                if (planta != null) chunk.setBlockState(pos, planta.getDefaultState(), false);
            }
        }
    }

    /** Cuelga frutas bajo las hojas de los arboles. */
    public static void frutas(WorldChunk chunk) {
        ChunkPos cp = chunk.getPos();
        Block[] frutas = {QuiuMod.FRUTA_ECORIA_BLOCK, QuiuMod.FRUTA_SOLARIA_BLOCK,
                QuiuMod.FRUTA_VISIONERA_BLOCK, QuiuMod.FRUTA_VIVINA_BLOCK};
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = cp.getStartX() + dx;
                int z = cp.getStartZ() + dz;
                int h = hash(x * 31 + 7, z * 17 - 3);
                if (Math.floorMod(h, 22) != 0) continue;
                int top = chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, x, z) - 1;
                for (int y = top; y > top - 32; y--) {
                    pos.set(x, y, z);
                    if (!(chunk.getBlockState(pos).getBlock() instanceof LeavesBlock)) continue;
                    pos.set(x, y - 1, z);
                    if (chunk.getBlockState(pos).isAir()) {
                        chunk.setBlockState(pos, frutas[Math.floorMod(h >>> 8, 4)].getDefaultState(), false);
                        break;
                    }
                }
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
