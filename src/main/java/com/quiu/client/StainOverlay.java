package com.quiu.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.quiu.QuiuMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Manchas moradas en la pantalla. Cada cubo que te da agrega una mancha (un recorte
 * distinto de la imagen), asi que cuantos mas cubos, mas se llena la pantalla.
 * Las manchas se van desvaneciendo solas.
 */
public final class StainOverlay {
    private static final Identifier TEX = QuiuMod.id("textures/misc/mancha_morada.png");
    private static final int TEX_W = 960;
    private static final int TEX_H = 624;
    /** Ticks que dura cada mancha (600 = 30 segundos). */
    private static final int LIFE = 600;
    /** Ticks del desvanecido final. */
    private static final int FADE = 160;
    /** Maximo de manchas a la vez. */
    private static final int MAX = 14;

    private static final Random RNG = new Random();
    private static final List<Stain> STAINS = new ArrayList<>();

    private static final class Stain {
        final int u, v, rw, rh;
        int age = 0;

        Stain() {
            this.rw = (int) (TEX_W * (0.55 + RNG.nextDouble() * 0.30));
            this.rh = (int) (TEX_H * (0.55 + RNG.nextDouble() * 0.30));
            this.u = RNG.nextInt(TEX_W - this.rw + 1);
            this.v = RNG.nextInt(TEX_H - this.rh + 1);
        }
    }

    private StainOverlay() {
    }

    public static void add(int amount) {
        for (int i = 0; i < amount; i++) {
            STAINS.add(new Stain());
        }
        while (STAINS.size() > MAX) {
            STAINS.remove(0);
        }
    }

    public static void tick() {
        if (MinecraftClient.getInstance().player == null) {
            STAINS.clear();
            return;
        }
        STAINS.removeIf(s -> ++s.age >= LIFE);
    }

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        if (STAINS.isEmpty()) return;
        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (Stain s : STAINS) {
            float a = Math.min(1.0F, (LIFE - s.age) / (float) FADE) * 0.85F;
            ctx.setShaderColor(1.0F, 1.0F, 1.0F, a);
            ctx.drawTexture(TEX, 0, 0, w, h, (float) s.u, (float) s.v, s.rw, s.rh, TEX_W, TEX_H);
        }
        ctx.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }
}
