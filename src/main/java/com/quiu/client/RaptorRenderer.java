package com.quiu.client;

import com.quiu.entity.RaptorEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class RaptorRenderer<T extends RaptorEntity> extends GeoEntityRenderer<T> {
    public RaptorRenderer(EntityRendererFactory.Context context, String name) {
        super(context, new RaptorModel<T>(name));
        this.shadowRadius = 0.9F;
    }

    /** Sin el giro de muerte de vanilla: la animacion de muerte ya lo hace. */
    protected float getDeathMaxRotation(T animatable) {
        return 0.0F;
    }
}
