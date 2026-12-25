package com.quiu;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.render.RenderLayer;
import com.quiu.client.SacoScreen;
import com.quiu.client.ChoneliaRenderer;
import com.quiu.client.DactyloClient;
import com.quiu.client.FluviosaurusRenderer;
import com.quiu.client.GigantoceratopsRenderer;
import com.quiu.client.MolluscoRocosoRenderer;
import com.quiu.client.NarvalRenderer;
import com.quiu.client.ZarinosaOverlay;
import com.quiu.client.ZarinosaRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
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
        EntityRendererRegistry.register(QuiuMod.REPTISAURIO_SALVAJE, ctx -> new RaptorRenderer<>(ctx, "reptisaurio_salvaje"));
        EntityRendererRegistry.register(QuiuMod.CHELONIA, ChoneliaRenderer::new);
        EntityRendererRegistry.register(QuiuMod.NARVAL, NarvalRenderer::new);
        EntityRendererRegistry.register(QuiuMod.ZARINOSA_ESPIGUEYA, ZarinosaRenderer::new);
        EntityRendererRegistry.register(QuiuMod.MOLUSCO_ROCOSO, MolluscoRocosoRenderer::new);
        EntityRendererRegistry.register(QuiuMod.FLUVIOSAURUS, FluviosaurusRenderer::new);
        EntityRendererRegistry.register(QuiuMod.GIGANTOCERATOPS, GigantoceratopsRenderer::new);
        HudRenderCallback.EVENT.register(ZarinosaOverlay::render);
        HandledScreens.register(QuiuMod.SACO_HANDLER, SacoScreen::new);
        DactyloClient.register();
        com.quiu.client.PrimitiveArmorClient.register();
        com.quiu.client.MascaraClient.register();
        com.quiu.client.GuiaKey.register();
        net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap.INSTANCE.putBlocks(net.minecraft.client.render.RenderLayer.getCutout(),
                QuiuPlantas.HELECHO, QuiuPlantas.FLOR, QuiuPlantas.MATORRAL);
    }
}
