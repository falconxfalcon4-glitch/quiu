package com.quiu;

import net.minecraft.block.Block;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

/** Fruta solaria: cubo dorado con bandas y enredaderas. Modelo: models/block/fruta_solaria.json (fuente: blockbench/fruta_solaria.bbmodel). */
public class FrutaSolariaBlock extends HangingFruitBlock {
    private static final VoxelShape SHAPE = VoxelShapes.union(
            Block.createCuboidShape(5.5, 5.3, 3.5, 14.5, 14.3, 12.5),   // cubo
            Block.createCuboidShape(1.2, 3.7, 3.3, 5.5, 15.5, 8.8));    // enredaderas (caja que las envuelve)
    public FrutaSolariaBlock(Settings settings) {
        super(settings, SHAPE);
    }
}
