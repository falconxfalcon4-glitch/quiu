package com.quiu.client;

import com.quiu.QuiuArmor;
import com.quiu.QuiuMod;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;

/** Registra el modelo 3D propio de la armadura primitiva y su renderer. */
public final class PrimitiveArmorClient {
    private PrimitiveArmorClient() {}

    public static final EntityModelLayer LAYER = new EntityModelLayer(QuiuMod.id("armadura_primitiva"), "main");
    private static final Identifier TEXTURE = QuiuMod.id("textures/armor/armadura_primitiva.png");

    private static PrimitiveArmorModel model;

    public static void register() {
        EntityModelLayerRegistry.registerModelLayer(LAYER, PrimitiveArmorModel::getTexturedModelData);

        ArmorRenderer renderer = (matrices, vertexConsumers, stack, entity, slot, light, contextModel) -> {
            if (model == null) {
                model = new PrimitiveArmorModel(MinecraftClient.getInstance().getEntityModelLoader().getModelPart(LAYER));
            }
            contextModel.copyBipedStateTo(model);
            model.showSlot(slot);
            ArmorRenderer.renderPart(matrices, vertexConsumers, light, stack, model, TEXTURE);
        };
        ArmorRenderer.register(renderer, QuiuArmor.CASCO, QuiuArmor.PECHERA, QuiuArmor.PANTALONES, QuiuArmor.BOTAS);
    }
}
