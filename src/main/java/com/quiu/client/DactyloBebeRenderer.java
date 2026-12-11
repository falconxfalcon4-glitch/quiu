package com.quiu.client;

import com.quiu.entity.DactyloBebeEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DactyloBebeRenderer extends GeoEntityRenderer<DactyloBebeEntity> {
    public DactyloBebeRenderer(EntityRendererFactory.Context context) {
        super(context, new DactyloBebeModel());
        this.shadowRadius = 0.4F;
    }

    /** Sin el giro de muerte de vanilla: la animacion de muerte ya lo hace. */
    protected float getDeathMaxRotation(DactyloBebeEntity animatable) {
        return 0.0F;
    }
}
