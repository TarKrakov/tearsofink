package com.tarkrakov.tearsofink.client.entity;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.client.fog.InkFog;
import com.tarkrakov.tearsofink.entity.ModMobs;
import com.tarkrakov.tearsofink.entity.ThirstyEntity;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public final class ThirstyRenderer extends MobRenderer<ThirstyEntity, ThirstyModel> {
    private static final ResourceLocation TEXTURE = TearsOfInk.id("textures/entity/thirsty_texture.png");
    private static final ResourceLocation MASK = TearsOfInk.id("textures/entity/thirsty_eyes.png");
    private static final RenderType NORMAL_EYES = RenderType.eyes(MASK);

    public static void register() {
        CoreShaderRegistrationCallback.EVENT.register(context ->
                context.register(TearsOfInk.id("thirsty_eyes"), DefaultVertexFormat.NEW_ENTITY,
                        shader -> EyeRenderType.shader = shader));
        EntityModelLayerRegistry.registerModelLayer(ThirstyModel.LAYER, ThirstyGeometry::createBodyLayer);
        EntityRendererRegistry.register(ModMobs.THIRSTY, ThirstyRenderer::new);
    }

    private ThirstyRenderer(EntityRendererProvider.Context context) {
        super(context, new ThirstyModel(context.bakeLayer(ThirstyModel.LAYER)), .34f);
        addLayer(new EyesLayer<>(this) {
            @Override public RenderType renderType() {
                return InkFog.shouldApply(Minecraft.getInstance().gameRenderer.getMainCamera())
                        ? EyeRenderType.LAYER : NORMAL_EYES;
            }
        });
    }

    @Override public ResourceLocation getTextureLocation(ThirstyEntity mob) { return TEXTURE; }
    @Override protected float getFlipDegrees(ThirstyEntity mob) { return 0; }

    /** Uses the opaque scene depth buffer and writes only emissive color. */
    private abstract static class EyeRenderType extends RenderType {
        private static ShaderInstance shader;
        private static final RenderType LAYER = create("thirsty_eyes", DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> shader))
                        .setTextureState(new TextureStateShard(MASK, false, false))
                        .setTransparencyState(ADDITIVE_TRANSPARENCY)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));

        private EyeRenderType() {
            super("thirsty_eyes", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false,
                    () -> {}, () -> {});
        }
    }
}
