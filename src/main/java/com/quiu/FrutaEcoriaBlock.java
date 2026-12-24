package com.quiu;

import net.minecraft.block.Block;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

/** Fruta ecoria: racimo de tres frutos. Modelo: models/block/fruta_ecoria.json (fuente: blockbench/fruta_ecoria.bbmodel). */
public class FrutaEcoriaBlock extends HangingFruitBlock {
    private static final VoxelShape SHAPE = VoxelShapes.union(
            Block.createCuboidShape(2.7, 8.2, 5.5, 5.7, 16.0, 8.5),     // fruto izquierdo
            Block.createCuboidShape(6.2, 2.4, 7.0, 9.3, 10.1, 10.0),    // fruto central
            Block.createCuboidShape(7.8, 6.6, 6.0, 13.4, 14.8, 9.0));   // fruto inclinado (caja que lo envuelve)

    public FrutaEcoriaBlock(Settings settings) {
        super(settings, SHAPE);
    }
}
