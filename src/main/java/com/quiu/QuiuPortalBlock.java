package com.quiu;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** Portal horizontal (plano, como el del End). Al tocarlo lleva al Centro Quiu; dentro de Quiu, de vuelta. */
public class QuiuPortalBlock extends Block {
    private static final VoxelShape SHAPE = Block.createCuboidShape(0, 6, 0, 16, 12, 16);

    public QuiuPortalBlock(Settings settings) {
        super(settings);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (world.isClient || !(entity instanceof ServerPlayerEntity player) || !player.isAlive()) return;
        if (world.getRegistryKey().equals(QuiuMod.QUIU_WORLD)) {
            QuiuTeleport.toOverworld(player);
        } else {
            QuiuTeleport.toQuiu(player);
        }
    }
}
