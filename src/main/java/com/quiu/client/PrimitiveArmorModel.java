package com.quiu.client;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;

/** Modelo de la armadura primitiva (generado desde armaduraprimitiva.bbmodel, textura 64x64). */
public class PrimitiveArmorModel extends BipedEntityModel<LivingEntity> {
    private final ModelPart rightLegLayer, leftLegLayer, rightBoot, leftBoot;

    public PrimitiveArmorModel(ModelPart root) {
        super(root);
        this.rightLegLayer = root.getChild("right_leg").getChild("leg_layer");
        this.leftLegLayer = root.getChild("left_leg").getChild("leg_layer");
        this.rightBoot = root.getChild("right_leg").getChild("boot");
        this.leftBoot = root.getChild("left_leg").getChild("boot");
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        ModelPartData head = root.addChild("head", ModelPartBuilder.create().uv(0, 0).cuboid(-4F, -8F, -4F, 8F, 8F, 8F, new Dilation(0.5F)), ModelTransform.pivot(0F, 0F, 0F));
        head.addChild("crown_base", ModelPartBuilder.create().uv(43, 25).cuboid(-2F, -9F, -2F, 4F, 1F, 4F, Dilation.NONE), ModelTransform.NONE);
        head.addChild("leaf_1", ModelPartBuilder.create().uv(45, 16).cuboid(-2F, -1F, -2F, 4F, 0F, 4F, Dilation.NONE), ModelTransform.of(-1.7F, -10F, 0F, 0.000000F, 0.000000F, -2.225295F));
        head.addChild("leaf_2", ModelPartBuilder.create().uv(45, 16).cuboid(-2F, -1F, -2F, 4F, 0F, 4F, Dilation.NONE), ModelTransform.of(3.3F, -8.6F, 0F, 0.055888F, 0.029555F, -0.700869F));
        head.addChild("leaf_3", ModelPartBuilder.create().uv(46, 16).cuboid(-2F, -1F, -2F, 3F, 0F, 4F, Dilation.NONE), ModelTransform.of(0.1F, -8.7F, 4F, 1.566476F, -1.191315F, -1.585166F));
        head.addChild("leaf_4", ModelPartBuilder.create().uv(46, 16).cuboid(-2F, -1F, -2F, 3F, 0F, 4F, Dilation.NONE), ModelTransform.of(-0.2F, -9F, -4.1F, -1.666650F, 1.075964F, -1.700388F));
        head.addChild("leaf_5", ModelPartBuilder.create().uv(48, 18).cuboid(-2F, -1F, 0F, 3F, 0F, 2F, Dilation.NONE), ModelTransform.of(2.9F, -9.3F, -4F, -0.483201F, 0.474501F, -0.936385F));
        head.addChild("leaf_6", ModelPartBuilder.create().uv(47, 18).cuboid(-2F, -1F, 0F, 4F, 0F, 2F, Dilation.NONE), ModelTransform.of(3.4F, -8.7F, 2F, 0.198299F, -0.583189F, -0.677212F));
        head.addChild("leaf_7", ModelPartBuilder.create().uv(47, 18).cuboid(-2F, -1F, 0F, 4F, 0F, 2F, Dilation.NONE), ModelTransform.of(-2.3F, -8.4F, 3.4F, 2.772779F, -0.418343F, -2.510409F));
        head.addChild("leaf_8", ModelPartBuilder.create().uv(48, 18).cuboid(-2F, -1F, 0F, 3F, 0F, 2F, Dilation.NONE), ModelTransform.of(-3.6F, -9.1F, -2.3F, -2.567627F, 0.785967F, -2.226654F));
        head.addChild("leaf_9", ModelPartBuilder.create().uv(44, 40).cuboid(-2F, -1F, -2F, 4F, 0F, 4F, Dilation.NONE), ModelTransform.of(-1.5F, -11F, 0F, -0.034013F, 0.007851F, -1.998536F));
        head.addChild("leaf_10", ModelPartBuilder.create().uv(44, 39).cuboid(-2F, -1F, -2F, 4F, 0F, 4F, Dilation.NONE), ModelTransform.of(3.3F, -9.6F, 0F, 0.039908F, 0.049037F, -1.102142F));
        head.addChild("leaf_11", ModelPartBuilder.create().uv(44, 41).cuboid(-2F, -1F, -2F, 3F, 0F, 4F, Dilation.NONE), ModelTransform.of(0.1F, -9.5F, 3.6F, 1.568182F, -0.912064F, -1.587111F));
        head.addChild("leaf_12", ModelPartBuilder.create().uv(43, 53).cuboid(-2F, -1F, -2F, 3F, 0F, 4F, Dilation.NONE), ModelTransform.of(0.1F, -9.9F, -4F, -1.546270F, 0.799345F, -1.537536F));
        root.addChild("hat", ModelPartBuilder.create(), ModelTransform.NONE);
        ModelPartData body = root.addChild("body", ModelPartBuilder.create().uv(0, 16).cuboid(-4F, 0F, -2F, 8F, 12F, 4F, new Dilation(0.25F)), ModelTransform.pivot(0F, 0F, 0F));
        ModelPartData ra = root.addChild("right_arm", ModelPartBuilder.create().uv(24, 16).cuboid(-2.8F, -2F, -2F, 4F, 12F, 4F, new Dilation(0.25F)), ModelTransform.pivot(-5F, 2F, 0F));
        ModelPartData la = root.addChild("left_arm", ModelPartBuilder.create().uv(0, 32).cuboid(-0.6F, -2F, -2F, 4F, 12F, 4F, new Dilation(0.25F)), ModelTransform.pivot(5F, 2F, 0F));
        ModelPartData rl = root.addChild("right_leg", ModelPartBuilder.create(), ModelTransform.pivot(-1.9F, 12F, 0F));
        rl.addChild("leg_layer", ModelPartBuilder.create().uv(16, 32).cuboid(-2F, 0F, -2F, 4F, 12F, 4F, new Dilation(0.25F)), ModelTransform.NONE);
        rl.addChild("boot", ModelPartBuilder.create().uv(-1, 47).cuboid(-1.9F, 8F, -2.5F, 4F, 4F, 5F, Dilation.NONE), ModelTransform.NONE);
        ModelPartData ll = root.addChild("left_leg", ModelPartBuilder.create(), ModelTransform.pivot(1.9F, 12F, 0F));
        ll.addChild("leg_layer", ModelPartBuilder.create().uv(32, 0).cuboid(-2F, 0F, -2F, 4F, 12F, 4F, new Dilation(0.25F)), ModelTransform.NONE);
        ll.addChild("boot", ModelPartBuilder.create().uv(15, 47).cuboid(-1.6F, 8F, -2.6F, 4F, 4F, 5F, Dilation.NONE), ModelTransform.NONE);
        return TexturedModelData.of(data, 64, 64);
    }

    /** Muestra solo la pieza que corresponde al slot equipado. */
    public void showSlot(EquipmentSlot slot) {
        this.setVisible(false);
        this.hat.visible = false;
        this.rightLegLayer.visible = false;
        this.leftLegLayer.visible = false;
        this.rightBoot.visible = false;
        this.leftBoot.visible = false;
        switch (slot) {
            case HEAD -> this.head.visible = true;
            case CHEST -> {
                this.body.visible = true;
                this.rightArm.visible = true;
                this.leftArm.visible = true;
            }
            case LEGS -> {
                this.rightLeg.visible = true;
                this.leftLeg.visible = true;
                this.rightLegLayer.visible = true;
                this.leftLegLayer.visible = true;
            }
            case FEET -> {
                this.rightLeg.visible = true;
                this.leftLeg.visible = true;
                this.rightBoot.visible = true;
                this.leftBoot.visible = true;
            }
            default -> {
            }
        }
    }
}
