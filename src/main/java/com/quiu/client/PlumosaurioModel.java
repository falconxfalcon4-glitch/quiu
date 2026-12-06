package com.quiu.client;

import com.quiu.QuiuMod;
import com.quiu.entity.PlumosaurioEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class PlumosaurioModel extends GeoModel<PlumosaurioEntity> {
    @Override
    public Identifier getModelResource(PlumosaurioEntity animatable) {
        return QuiuMod.id("geo/plumosaurio.geo.json");
    }

    @Override
    public Identifier getTextureResource(PlumosaurioEntity animatable) {
        return QuiuMod.id("textures/entity/plumosaurio.png");
    }

    @Override
    public Identifier getAnimationResource(PlumosaurioEntity animatable) {
        return QuiuMod.id("animations/plumosaurio.animation.json");
    }
}
