package com.quiu;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.render.RenderLayer;

public class QuiuClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutoutMipped(), QuiuMod.TREE_A_LEAVES, QuiuMod.TREE_B_LEAVES);
        BlockRenderLayerMap.INSTANCE.putBlock(QuiuMod.ROPE, RenderLayer.getCutout());
    }
}
