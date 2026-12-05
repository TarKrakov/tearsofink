package com.tarkrakov.tearsofink.client.entity;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.entity.ModMobs;
import com.tarkrakov.tearsofink.entity.SretenieEntity;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public final class SretenieRenderer extends MobRenderer<SretenieEntity, SretenieModel> {
    private static final ResourceLocation ATLAS = TearsOfInk.id("textures/entity/sretenie.png");

    public static void register() {
        EntityModelLayerRegistry.registerModelLayer(SretenieModel.LAYER, SretenieGeometry::createBodyLayer);
        EntityRendererRegistry.register(ModMobs.SRETENIE, SretenieRenderer::new);
    }

    private SretenieRenderer(EntityRendererProvider.Context context) {
        super(context, new SretenieModel(context.bakeLayer(SretenieModel.LAYER)), .95f);
    }

    @Override public ResourceLocation getTextureLocation(SretenieEntity mob) { return ATLAS; }
    @Override protected float getFlipDegrees(SretenieEntity mob) { return 0; }

    @Override
    public boolean shouldRender(SretenieEntity mob, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(mob, frustum, x, y, z)
                || mob.shouldRender(x, y, z) && frustum.isVisible(mob.getBoundingBox().inflate(2, 1.65, 2));
    }
}
