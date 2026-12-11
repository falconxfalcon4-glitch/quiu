package com.quiu.client;

import com.quiu.entity.FluviosaurusEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class FluviosaurusRenderer extends GeoEntityRenderer<FluviosaurusEntity> {
    public FluviosaurusRenderer(EntityRendererFactory.Context context) {
        super(context, new FluviosaurusModel());
        this.shadowRadius = 0.9F;
    }

    /** Sin el giro de muerte de vanilla: la animacion de muerte ya lo hace. */
    protected float getDeathMaxRotation(FluviosaurusEntity animatable) {
        return 0.0F;
    }
}
