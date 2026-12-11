package com.quiu.client;

import com.quiu.QuiuMod;
import com.quiu.entity.ZarinosaEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class ZarinosaModel extends GeoModel<ZarinosaEntity> {
    @Override
    public Identifier getModelResource(ZarinosaEntity animatable) {
        return QuiuMod.id("geo/zarinosa_espigueya.geo.json");
    }

    @Override
    public Identifier getTextureResource(ZarinosaEntity animatable) {
        return QuiuMod.id("textures/entity/zarinosa_espigueya.png");
    }

    @Override
    public Identifier getAnimationResource(ZarinosaEntity animatable) {
        return QuiuMod.id("animations/zarinosa_espigueya.animation.json");
    }
}
