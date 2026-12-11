package com.quiu.client;

import com.quiu.QuiuMod;
import com.quiu.net.StainPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

/** Parte cliente del Dactylo bebe: renderers + manchas en pantalla. Se llama desde QuiuClient. */
public final class DactyloClient {
    private DactyloClient() {
    }

    public static void register() {
        EntityRendererRegistry.register(QuiuMod.DACTYLO_BEBE, DactyloBebeRenderer::new);
        EntityRendererRegistry.register(QuiuMod.DACTYLO_CUBO, DactyloCuboRenderer::new);

        ClientPlayNetworking.registerGlobalReceiver(StainPayload.ID,
                (payload, context) -> StainOverlay.add(payload.amount()));
        ClientTickEvents.END_CLIENT_TICK.register(client -> StainOverlay.tick());
        HudRenderCallback.EVENT.register(StainOverlay::render);
    }
}
