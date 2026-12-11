package com.quiu.client;

import com.quiu.entity.ZarinosaEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ZarinosaRenderer extends GeoEntityRenderer<ZarinosaEntity> {
    public ZarinosaRenderer(EntityRendererFactory.Context context) {
        super(context, new ZarinosaModel());
        this.shadowRadius = 0.3F;
    }

    /** Sin el giro de muerte de vanilla: la animacion de muerte ya lo hace. */
    protected float getDeathMaxRotation(ZarinosaEntity animatable) {
        return 0.0F;
    }
}
