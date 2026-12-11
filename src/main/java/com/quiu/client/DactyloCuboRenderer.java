package com.quiu.client;

import com.quiu.entity.DactyloCuboEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.util.math.BlockPos;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DactyloCuboRenderer extends GeoEntityRenderer<DactyloCuboEntity> {
    public DactyloCuboRenderer(EntityRendererFactory.Context context) {
        super(context, new DactyloCuboModel());
        this.shadowRadius = 0.0F;
    }

    /** Brilla siempre (luz maxima), como una bola magica. */
    @Override
    protected int getBlockLight(DactyloCuboEntity entity, BlockPos pos) {
        return 15;
    }
}
