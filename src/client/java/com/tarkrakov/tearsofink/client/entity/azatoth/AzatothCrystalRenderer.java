package com.tarkrakov.tearsofink.client.entity.azatoth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.entity.ModMobs;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothCrystal;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Temporary mortised stone plinth and angular ink prism. UV coordinates address the 64x64 atlas. */
final class AzatothCrystalRenderer extends EntityRenderer<AzatothCrystal> {
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(TearsOfInk.id("azatoth_crystal"), "main");
    private static final ResourceLocation TEXTURE = TearsOfInk.id("textures/entity/azatoth_crystal.png");
    private final ModelPart plinth, prism;

    static void register() {
        EntityModelLayerRegistry.registerModelLayer(LAYER, AzatothCrystalRenderer::layer);
        EntityRendererRegistry.register(ModMobs.AZATOTH_CRYSTAL, AzatothCrystalRenderer::new);
    }

    private AzatothCrystalRenderer(EntityRendererProvider.Context context) {
        super(context);
        var root = context.bakeLayer(LAYER);
        plinth = root.getChild("plinth");
        prism = root.getChild("prism");
        shadowRadius = .5f;
    }

    private static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("plinth", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-8, -3, -8, 16, 3, 16).texOffs(0, 20)
                .addBox(-6, -6, -6, 12, 3, 12), PartPose.ZERO);
        var crystal = mesh.getRoot().addOrReplaceChild("prism",
                CubeListBuilder.create().texOffs(0, 36).addBox(-4, -8, -4, 8, 16, 8), PartPose.offset(0, -17, 0));
        crystal.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(33, 37)
                .addBox(-3, -3, -3, 6, 6, 6), PartPose.offsetAndRotation(0, -8, 0, .72f, .52f, .72f));
        crystal.addOrReplaceChild("shard", CubeListBuilder.create().texOffs(34, 51)
                .addBox(-1.5f, -3, -1.5f, 3, 7, 3), PartPose.offsetAndRotation(-5, 2, 1, .52f, 0, -.38f));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ResourceLocation getTextureLocation(AzatothCrystal crystal) { return TEXTURE; }

    @Override public void render(AzatothCrystal crystal, float yaw, float partial, PoseStack stack,
                                 MultiBufferSource buffers, int light) {
        stack.pushPose();
        stack.scale(1, -1, 1);
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        plinth.render(stack, out, light, OverlayTexture.NO_OVERLAY);
        float t = crystal.tickCount + partial;
        stack.translate(0, -.075 * Mth.sin(t * .10f), 0);
        stack.mulPose(Axis.YP.rotation(t * .035f));
        int tint = crystal.hurtTime > 0 ? 0xffc7ffe1 : 0xffffffff;
        prism.render(stack, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, tint);
        stack.popPose();
        super.render(crystal, yaw, partial, stack, buffers, light);
    }
}
