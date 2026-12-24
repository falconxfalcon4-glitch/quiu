package com.quiu.client;

import com.quiu.QuiuArmor;
import com.quiu.QuiuMod;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.util.Identifier;

/** Dibuja la mascara anti esporas sobre la cabeza de quien la lleva. */
public final class MascaraClient {
    private MascaraClient() {}

    private static final Identifier TEXTURE = QuiuMod.id("textures/armor/mascara_anti_esporas.png");

    public static void register() {
        ArmorRenderer renderer = (matrices, vertexConsumers, stack, entity, slot, light, contextModel) -> {
            VertexConsumer consumer = ItemRenderer.getArmorGlintConsumer(vertexConsumers,
                    RenderLayer.getArmorCutoutNoCull(TEXTURE), stack.hasGlint());
            matrices.push();
            contextModel.head.rotate(matrices);
            MascaraModel.render(matrices, consumer, light);
            matrices.pop();
        };
        ArmorRenderer.register(renderer, QuiuArmor.MASCARA);
    }
}
