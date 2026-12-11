package com.quiu.client;

import com.quiu.QuiuMod;
import com.quiu.entity.ChoneliaEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class ChoneliaModel extends GeoModel<ChoneliaEntity> {
    @Override
    public Identifier getModelResource(ChoneliaEntity animatable) {
        return QuiuMod.id("geo/chelonia.geo.json");
    }

    @Override
    public Identifier getTextureResource(ChoneliaEntity animatable) {
        return QuiuMod.id("textures/entity/chelonia.png");
    }

    @Override
    public Identifier getAnimationResource(ChoneliaEntity animatable) {
        return QuiuMod.id("animations/chelonia.animation.json");
    }
}
