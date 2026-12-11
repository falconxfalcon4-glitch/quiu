package com.quiu.client;

import com.quiu.QuiuMod;
import com.quiu.entity.MolluscoRocosoEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class MolluscoRocosoModel extends GeoModel<MolluscoRocosoEntity> {
    @Override
    public Identifier getModelResource(MolluscoRocosoEntity animatable) {
        return QuiuMod.id("geo/molusco_rocoso.geo.json");
    }

    @Override
    public Identifier getTextureResource(MolluscoRocosoEntity animatable) {
        return QuiuMod.id("textures/entity/molusco_rocoso.png");
    }

    @Override
    public Identifier getAnimationResource(MolluscoRocosoEntity animatable) {
        return QuiuMod.id("animations/molusco_rocoso.animation.json");
    }
}
