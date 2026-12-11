package com.quiu.client;

import com.quiu.QuiuMod;
import com.quiu.entity.GigantoceratopsEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class GigantoceratopsModel extends GeoModel<GigantoceratopsEntity> {
    @Override
    public Identifier getModelResource(GigantoceratopsEntity animatable) {
        return QuiuMod.id("geo/gigantoceratops.geo.json");
    }

    @Override
    public Identifier getTextureResource(GigantoceratopsEntity animatable) {
        return QuiuMod.id("textures/entity/gigantoceratops.png");
    }

    @Override
    public Identifier getAnimationResource(GigantoceratopsEntity animatable) {
        return QuiuMod.id("animations/gigantoceratops.animation.json");
    }
}
