package com.quiu.client;

import com.quiu.entity.ChoneliaEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ChoneliaRenderer extends GeoEntityRenderer<ChoneliaEntity> {
    public ChoneliaRenderer(EntityRendererFactory.Context context) {
        super(context, new ChoneliaModel());
        this.shadowRadius = 1.4F;
    }

    /** Sin el giro de muerte de vanilla: la animacion de muerte ya lo hace. */
    protected float getDeathMaxRotation(ChoneliaEntity animatable) {
        return 0.0F;
    }
}
