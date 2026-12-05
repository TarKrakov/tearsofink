package com.tarkrakov.tearsofink.client.pantheon;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tarkrakov.tearsofink.TearsOfInk;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Ordered screen-door coverage, rather than blending every internal surface of the model. */
abstract class LegendMemoryMaterial extends RenderType {
    private static ShaderInstance shader;
    private static final Map<ResourceLocation, RenderType> LAYERS = new HashMap<>();

    static void register() {
        CoreShaderRegistrationCallback.EVENT.register(context ->
                context.register(TearsOfInk.id("legend_memory"), DefaultVertexFormat.NEW_ENTITY,
                        loaded -> shader = loaded));
    }

    static RenderType layer(ResourceLocation texture) {
        return LAYERS.computeIfAbsent(texture, id -> create("legend_memory", DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS, 16384, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> shader))
                        .setTextureState(new TextureStateShard(id, false, false))
                        .setTransparencyState(NO_TRANSPARENCY)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_DEPTH_WRITE)
                        .createCompositeState(false)));
    }

    private LegendMemoryMaterial() {
        super("legend_memory", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 16384,
                false, false, () -> {}, () -> {});
    }
}
