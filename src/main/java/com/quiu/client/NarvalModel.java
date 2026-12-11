package com.quiu.client;

import com.quiu.QuiuMod;
import com.quiu.entity.NarvalEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class NarvalModel extends GeoModel<NarvalEntity> {
    @Override
    public Identifier getModelResource(NarvalEntity animatable) {
        return QuiuMod.id("geo/narval.geo.json");
    }

    @Override
    public Identifier getTextureResource(NarvalEntity animatable) {
        return QuiuMod.id("textures/entity/narval.png");
    }

    @Override
    public Identifier getAnimationResource(NarvalEntity animatable) {
        return QuiuMod.id("animations/narval.animation.json");
    }
}
