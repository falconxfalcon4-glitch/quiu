package com.quiu.client;

import com.quiu.entity.PlumosaurioEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class PlumosaurioRenderer extends GeoEntityRenderer<PlumosaurioEntity> {
    public PlumosaurioRenderer(EntityRendererFactory.Context context) {
        super(context, new PlumosaurioModel());
        this.shadowRadius = 3.4F;
    }

    /** Sin el giro de muerte de vanilla: la animacion de muerte ya lo hace. */
    protected float getDeathMaxRotation(PlumosaurioEntity animatable) {
        return 0.0F;
    }
}
