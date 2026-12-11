package com.quiu.client;

import com.quiu.entity.MolluscoRocosoEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MolluscoRocosoRenderer extends GeoEntityRenderer<MolluscoRocosoEntity> {
    public MolluscoRocosoRenderer(EntityRendererFactory.Context context) {
        super(context, new MolluscoRocosoModel());
        this.shadowRadius = 1.0F;
    }

    /** Sin el giro de muerte de vanilla: la animacion de muerte ya lo hace. */
    protected float getDeathMaxRotation(MolluscoRocosoEntity animatable) {
        return 0.0F;
    }
}
