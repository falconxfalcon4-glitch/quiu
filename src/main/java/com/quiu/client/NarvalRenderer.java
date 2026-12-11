package com.quiu.client;

import com.quiu.entity.NarvalEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class NarvalRenderer extends GeoEntityRenderer<NarvalEntity> {
    public NarvalRenderer(EntityRendererFactory.Context context) {
        super(context, new NarvalModel());
        this.shadowRadius = 0.6F;
    }

    /** Sin el giro de muerte de vanilla: la animacion de muerte ya lo hace. */
    protected float getDeathMaxRotation(NarvalEntity animatable) {
        return 0.0F;
    }
}
