package com.quiu.client;

import com.quiu.QuiuMod;
import com.quiu.entity.DactyloCuboEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class DactyloCuboModel extends GeoModel<DactyloCuboEntity> {
    @Override
    public Identifier getModelResource(DactyloCuboEntity animatable) {
        return QuiuMod.id("geo/dactylo_cubo.geo.json");
    }

    @Override
    public Identifier getTextureResource(DactyloCuboEntity animatable) {
        return QuiuMod.id("textures/entity/dactylo_cubo.png");
    }

    @Override
    public Identifier getAnimationResource(DactyloCuboEntity animatable) {
        return QuiuMod.id("animations/dactylo_cubo.animation.json");
    }
}
