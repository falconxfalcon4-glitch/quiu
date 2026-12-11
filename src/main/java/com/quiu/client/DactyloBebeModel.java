package com.quiu.client;

import com.quiu.QuiuMod;
import com.quiu.entity.DactyloBebeEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class DactyloBebeModel extends GeoModel<DactyloBebeEntity> {
    @Override
    public Identifier getModelResource(DactyloBebeEntity animatable) {
        return QuiuMod.id("geo/dactylo_bebe.geo.json");
    }

    @Override
    public Identifier getTextureResource(DactyloBebeEntity animatable) {
        return QuiuMod.id("textures/entity/dactylo_bebe.png");
    }

    @Override
    public Identifier getAnimationResource(DactyloBebeEntity animatable) {
        return QuiuMod.id("animations/dactylo_bebe.animation.json");
    }
}
