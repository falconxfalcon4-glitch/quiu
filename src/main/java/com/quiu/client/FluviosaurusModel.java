package com.quiu.client;

import com.quiu.QuiuMod;
import com.quiu.entity.FluviosaurusEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class FluviosaurusModel extends GeoModel<FluviosaurusEntity> {
    @Override
    public Identifier getModelResource(FluviosaurusEntity animatable) {
        return QuiuMod.id("geo/fluviosaurus.geo.json");
    }

    @Override
    public Identifier getTextureResource(FluviosaurusEntity animatable) {
        return QuiuMod.id("textures/entity/fluviosaurus.png");
    }

    @Override
    public Identifier getAnimationResource(FluviosaurusEntity animatable) {
        return QuiuMod.id("animations/fluviosaurus.animation.json");
    }
}
