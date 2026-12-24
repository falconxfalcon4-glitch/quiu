package com.quiu;

import net.minecraft.block.Block;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

/** Fruta vivina: fruto magenta con hojas verdes. Modelo: models/block/fruta_vivina.json (fuente: blockbench/fruta_vivina.bbmodel). */
public class FrutaVivinaBlock extends HangingFruitBlock {
    private static final VoxelShape SHAPE = VoxelShapes.union(
            Block.createCuboidShape(4.2, 0.0, 4.2, 11.8, 10.4, 11.8),   // cuerpo (girado 45 grados, por eso su caja envolvente)
            Block.createCuboidShape(5.0, 10.4, 7.2, 11.5, 16.0, 8.8));  // hojas
    public FrutaVivinaBlock(Settings settings) {
        super(settings, SHAPE);
    }
}
