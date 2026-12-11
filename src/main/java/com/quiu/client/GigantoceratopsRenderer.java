package com.quiu.client;

import com.quiu.entity.GigantoceratopsEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class GigantoceratopsRenderer extends GeoEntityRenderer<GigantoceratopsEntity> {
    public GigantoceratopsRenderer(EntityRendererFactory.Context context) {
        super(context, new GigantoceratopsModel());
        this.shadowRadius = 2.0F;
    }

    /** Sin el giro de muerte de vanilla: la animacion de muerte ya lo hace. */
    protected float getDeathMaxRotation(GigantoceratopsEntity animatable) {
        return 0.0F;
    }
}
