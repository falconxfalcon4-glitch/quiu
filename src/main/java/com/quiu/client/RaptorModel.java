package com.quiu.client;

import com.quiu.QuiuMod;
import com.quiu.entity.RaptorEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

/** Modelo generico: busca geo/NOMBRE.geo.json, textures/entity/NOMBRE.png, animations/NOMBRE.animation.json. */
public class RaptorModel<T extends RaptorEntity> extends GeoModel<T> {
    private final String name;

    public RaptorModel(String name) {
        this.name = name;
    }

    @Override
    public Identifier getModelResource(T animatable) {
        return QuiuMod.id("geo/" + name + ".geo.json");
    }

    @Override
    public Identifier getTextureResource(T animatable) {
        return QuiuMod.id("textures/entity/" + name + ".png");
    }

    @Override
    public Identifier getAnimationResource(T animatable) {
        return QuiuMod.id("animations/" + name + ".animation.json");
    }
}
