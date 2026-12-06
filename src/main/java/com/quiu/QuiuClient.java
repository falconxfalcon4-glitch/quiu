package com.quiu;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.RenderLayer;
import com.quiu.client.PlumosaurioRenderer;
import com.quiu.client.RaptorRenderer;

public class QuiuClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutoutMipped(), QuiuMod.TREE_A_LEAVES, QuiuMod.TREE_B_LEAVES);
        BlockRenderLayerMap.INSTANCE.putBlock(QuiuMod.ROPE, RenderLayer.getCutout());
        EntityRendererRegistry.register(QuiuMod.PLUMOSAURIO, PlumosaurioRenderer::new);
        EntityRendererRegistry.register(QuiuMod.VELOCIRAPTOR_VERDE, ctx -> new RaptorRenderer<>(ctx, "velociraptor_verde"));
        EntityRendererRegistry.register(QuiuMod.DINO_NARANJA, ctx -> new RaptorRenderer<>(ctx, "dino_naranja"));
    }
}
