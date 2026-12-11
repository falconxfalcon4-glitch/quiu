package com.quiu.client;

import com.quiu.entity.ZarinosaEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;

/**
 * Bordes verdes en la pantalla mientras llevas una Zarinosa espigueya en la cabeza.
 * Solo cliente: mira si el jugador local tiene una zarinosa como pasajera. Aparece y se
 * va suavemente, y pulsa un poco.
 */
public final class ZarinosaOverlay {
    /** Franjas por borde (mas = degradado mas suave). */
    private static final int STRIPS = 40;
    /** Que parte de la pantalla (del lado mas corto) ocupa el degradado. */
    private static final double DEPTH = 0.33;
    private static final int GREEN = 0x3FB618;

    private static float intensity = 0.0F;

    private ZarinosaOverlay() {
    }

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        ClientPlayerEntity player = MinecraftClient.getInstance().player;
        float target = (player != null && ZarinosaEntity.carriesOne(player)) ? 1.0F : 0.0F;
        intensity += (target - intensity) * 0.06F;
        if (intensity < 0.01F) {
            intensity = 0.0F;
            return;
        }

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        double pulse = 0.85 + 0.15 * Math.sin(System.currentTimeMillis() / 350.0);
        double depth = Math.min(w, h) * DEPTH;
        double step = depth / STRIPS;

        for (int i = 0; i < STRIPS; i++) {
            double f = 1.0 - (double) i / STRIPS;
            int a = (int) (255.0 * 0.8 * intensity * pulse * f * f);
            if (a <= 0) continue;
            int color = (a << 24) | GREEN;
            int t0 = (int) (i * step);
            int t1 = Math.max(t0 + 1, (int) ((i + 1) * step));
            ctx.fill(t0, 0, t1, h, color);          // izquierda
            ctx.fill(w - t1, 0, w - t0, h, color);  // derecha
            ctx.fill(0, t0, w, t1, color);          // arriba
            ctx.fill(0, h - t1, w, h - t0, color);  // abajo
        }
    }
}
