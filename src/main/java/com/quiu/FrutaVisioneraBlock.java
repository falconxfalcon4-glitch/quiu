package com.quiu;

import net.minecraft.block.Block;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

/** Fruta visionera: baya azul con motas amarillas y tallo verde. Modelo: models/block/fruta_visionera.json (fuente: blockbench/fruta_visionera.bbmodel). */
public class FrutaVisioneraBlock extends HangingFruitBlock {
    private static final VoxelShape SHAPE = VoxelShapes.union(
            Block.createCuboidShape(2.6, 0.0, 3.5, 13.4, 13.8, 12.5),   // cuerpo de la baya
            Block.createCuboidShape(7.0, 12.0, 6.8, 10.6, 16.0, 9.2));  // tallo
    public FrutaVisioneraBlock(Settings settings) {
        super(settings, SHAPE);
    }
}
