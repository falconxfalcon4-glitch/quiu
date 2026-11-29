package com.quiu;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.WorldChunk;

public class QuiuMod implements ModInitializer {
    public static final String MODID = "quiu";

    public static Identifier id(String path) {
        return Identifier.of(MODID, path);
    }

    public static final RegistryKey<World> QUIU_WORLD = RegistryKey.of(RegistryKeys.WORLD, id("hollow_earth"));
    public static final RegistryKey<Biome> RED_BIOME = RegistryKey.of(RegistryKeys.BIOME, id("bosque_rojizo"));

    private static <T extends Block> T register(String name, T block) {
        Registry.register(Registries.BLOCK, id(name), block);
        Registry.register(Registries.ITEM, id(name), new BlockItem(block, new Item.Settings()));
        return block;
    }

    public static final Block GRASS = register("grass", new Block(AbstractBlock.Settings.copy(Blocks.DIRT).sounds(BlockSoundGroup.GRASS)));
    public static final Block DIRT = register("dirt", new Block(AbstractBlock.Settings.copy(Blocks.DIRT)));
    public static final Block RED_DIRT = register("red_dirt", new Block(AbstractBlock.Settings.copy(Blocks.DIRT)));

    public static final Block TREE_A_LOG = register("tree_a_log", new PillarBlock(AbstractBlock.Settings.copy(Blocks.OAK_LOG)));
    public static final Block TREE_A_LEAVES = register("tree_a_leaves", new LeavesBlock(AbstractBlock.Settings.copy(Blocks.OAK_LEAVES)));
    public static final Block TREE_B_LOG = register("tree_b_log", new PillarBlock(AbstractBlock.Settings.copy(Blocks.OAK_LOG)));
    public static final Block TREE_B_LEAVES = register("tree_b_leaves", new LeavesBlock(AbstractBlock.Settings.copy(Blocks.OAK_LEAVES)));

    public static final Block PORTAL = register("portal", new QuiuPortalBlock(
            AbstractBlock.Settings.create().noCollision().strength(-1.0F, 3600000.0F).dropsNothing()
                    .luminance(state -> 8).pistonBehavior(PistonBehavior.BLOCK)));
    public static final Block ROPE = register("rope", new RopeBlock(
            AbstractBlock.Settings.create().noCollision().nonOpaque().strength(0.4F)
                    .sounds(BlockSoundGroup.LADDER).pistonBehavior(PistonBehavior.DESTROY)));

    public static final ItemGroup GROUP = Registry.register(Registries.ITEM_GROUP, id("main"),
            FabricItemGroup.builder()
                    .displayName(Text.translatable("itemGroup.quiu"))
                    .icon(() -> new ItemStack(GRASS))
                    .entries((ctx, entries) -> {
                        entries.add(PORTAL);
                        entries.add(ROPE);
                        entries.add(GRASS);
                        entries.add(DIRT);
                        entries.add(RED_DIRT);
                        entries.add(TREE_A_LOG);
                        entries.add(TREE_A_LEAVES);
                        entries.add(TREE_B_LOG);
                        entries.add(TREE_B_LEAVES);
                    }).build());

    @Override
    public void onInitialize() {
        ServerChunkEvents.CHUNK_LOAD.register(QuiuMod::onChunkLoad);
        ServerTickEvents.END_SERVER_TICK.register(QuiuTeleport::tick);
        CommandRegistrationCallback.EVENT.register(QuiuCommands::register);
    }

    /** Cambia el pasto/tierra de vanilla por los bloques de Quiu, solo dentro de la dimension. */
    private static void onChunkLoad(ServerWorld world, WorldChunk chunk) {
        if (!world.getRegistryKey().equals(QUIU_WORLD)) return;

        ChunkPos cp = chunk.getPos();
        int minX = cp.getStartX();
        int minZ = cp.getStartZ();
        BlockState grass = GRASS.getDefaultState();
        BlockState dirt = DIRT.getDefaultState();
        BlockState red = RED_DIRT.getDefaultState();
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int x = minX + dx;
                int z = minZ + dz;
                int top = chunk.sampleHeightmap(Heightmap.Type.OCEAN_FLOOR, x, z);
                boolean redZone = chunk.getBiomeForNoiseGen(x >> 2, top >> 2, z >> 2).matchesKey(RED_BIOME);
                boolean seenGround = false;
                for (int y = top; y > top - 48 && y > chunk.getBottomY(); y--) {
                    pos.set(x, y, z);
                    BlockState s = chunk.getBlockState(pos);
                    BlockState rep = null;
                    if (s.isOf(Blocks.GRASS_BLOCK)) {
                        rep = redZone ? red : grass;
                    } else if (s.isOf(Blocks.DIRT) || s.isOf(Blocks.COARSE_DIRT) || s.isOf(Blocks.PODZOL) || s.isOf(Blocks.ROOTED_DIRT)) {
                        rep = redZone ? red : dirt;
                    }
                    if (rep != null) {
                        chunk.setBlockState(pos, rep, false);
                        seenGround = true;
                    } else if (seenGround) {
                        break;
                    }
                }
            }
        }
    }
}
