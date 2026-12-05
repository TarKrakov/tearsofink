package com.tarkrakov.tearsofink.client.pantheon;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.client.entity.azatoth.AzatothRenderer;
import com.tarkrakov.tearsofink.client.entity.azatoth.AzatothRig;
import com.tarkrakov.tearsofink.client.entity.berengar.BerengarModel;
import com.tarkrakov.tearsofink.client.entity.berengar.BerengarRenderer;
import com.tarkrakov.tearsofink.client.entity.orion.OrionModel;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothFinale;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothPose;
import com.tarkrakov.tearsofink.entity.berengar.BerengarPose;
import com.tarkrakov.tearsofink.entity.berengar.BerengarTuning;
import com.tarkrakov.tearsofink.entity.orion.OrionCombat;
import com.tarkrakov.tearsofink.pantheon.LegendMemories;
import com.tarkrakov.tearsofink.pantheon.PrestigeReward;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.util.Map;

public final class LegendMemoryRenderer implements BlockEntityRenderer<LegendMemories.Memory> {
    private static final float ORION_FRAME = .50f;
    private static final float BERENGAR_FRAME = 6.55f;
    private static final float AZATOTH_FRAME = 4.50f;
    private static final int GOLD_LIGHT = 0xcaffffff;
    private static final Map<PrestigeReward, String> SOURCE_TEXTURES = Map.of(
            PrestigeReward.ORION, "textures/entity/orion_texture.png",
            PrestigeReward.BERENGAR, "textures/entity/berengar_phase2.png",
            PrestigeReward.AZATOTH, "textures/entity/azatoth.png");
    private static Frustum frustum;

    private final ModelPart orion;
    private final ModelPart berengar;
    private final AzatothRig azatoth;
    private final AzatothPose.Staff floatingStaff;

    public LegendMemoryRenderer(BlockEntityRendererProvider.Context context) {
        var orionModel = new OrionModel(context.bakeLayer(OrionModel.LAYER));
        orionModel.apply(OrionCombat.Clip.EMPOWER, ORION_FRAME);
        orion = orionModel.root();

        var berengarModel = new BerengarModel(context.bakeLayer(BerengarRenderer.LAYER));
        berengarModel.apply(BerengarPose.sample("death", BERENGAR_FRAME), true);
        berengar = berengarModel.root();

        azatoth = new AzatothRig(context.bakeLayer(AzatothRenderer.LAYER));
        var applause = AzatothPose.authored("applause", AZATOTH_FRAME);
        azatoth.apply(applause);
        var released = AzatothPose.authored("applause", AzatothFinale.RELEASE).staffFrame(Vec3.ZERO, 180);
        floatingStaff = AzatothFinale.floating(released, applause.staffFrame(Vec3.ZERO, 180), AZATOTH_FRAME);
        azatoth.staff().setPos(0, 0, 0);
        azatoth.staff().setRotation(0, 0, 0);
    }

    public static void register() {
        BlockEntityRenderers.register(LegendMemories.type(), LegendMemoryRenderer::new);
        WorldRenderEvents.AFTER_SETUP.register(context -> frustum = context.frustum());
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public ResourceLocation getFabricId() { return TearsOfInk.id("legend_memory_material"); }

            @Override public void onResourceManagerReload(ResourceManager resources) {
                for (var entry : SOURCE_TEXTURES.entrySet()) {
                    try (var stream = resources.open(TearsOfInk.id(entry.getValue()));
                         var source = NativeImage.read(stream)) {
                        var gold = source.mappedCopy(LegendMemoryRenderer::gold);
                        Minecraft.getInstance().getTextureManager().register(material(entry.getKey()), new DynamicTexture(gold));
                    } catch (IOException | RuntimeException error) {
                        TearsOfInk.LOGGER.error("Cannot build gold material for {}", entry.getKey().id(), error);
                    }
                }
            }
        });
    }

    private static ResourceLocation material(PrestigeReward reward) {
        return TearsOfInk.id("dynamic/legend_memory/" + reward.id());
    }

    /** NativeImage stores ABGR pixels. Keep the cutout mask and remap luminance into warm gold. */
    private static int gold(int pixel) {
        int luma = (54 * (pixel & 255) + 183 * ((pixel >>> 8) & 255) + 19 * ((pixel >>> 16) & 255)) >>> 8;
        int red = 220 + luma * 35 / 255;
        int green = 131 + luma * 99 / 255;
        int blue = 38 + luma * 116 / 255;
        return (pixel & 0xff000000) | (blue << 16) | (green << 8) | red;
    }

    @Override public boolean shouldRenderOffScreen(LegendMemories.Memory memory) { return true; }
    @Override public int getViewDistance() { return 48; }

    @Override
    public boolean shouldRender(LegendMemories.Memory memory, Vec3 camera) {
        return BlockEntityRenderer.super.shouldRender(memory, camera)
                && (frustum == null || frustum.isVisible(memory.bounds()));
    }

    @Override
    public void render(LegendMemories.Memory memory, float partial, PoseStack stack, MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        var reward = memory.reward();
        var out = buffers.getBuffer(RenderType.entityTranslucent(material(reward)));
        stack.pushPose();
        stack.translate(.5, 3 / 16.0, .5);
        stack.mulPose(Axis.YP.rotationDegrees(180 - memory.facing().toYRot()));
        if (reward == PrestigeReward.ORION) pose(orion, stack, out, OrionCombat.SCALE, 1.501);
        else if (reward == PrestigeReward.BERENGAR) pose(berengar, stack, out, BerengarTuning.SCALE, 1.5);
        else if (reward == PrestigeReward.AZATOTH) {
            var staff = azatoth.staff();
            staff.visible = false;
            pose(azatoth.root(), stack, out, AzatothPose.SCALE, AzatothPose.GROUND_OFFSET);
            staff.visible = true;
            Vec3 at = floatingStaff.pivot();
            stack.translate(at.x, at.y, at.z);
            stack.mulPose(floatingStaff.rotation());
            stack.scale(AzatothPose.SCALE, AzatothPose.SCALE, AzatothPose.SCALE);
            draw(staff, stack, out);
        }
        stack.popPose();
    }

    private static void pose(ModelPart model, PoseStack stack, VertexConsumer out, float scale, double ground) {
        stack.pushPose();
        stack.scale(-scale, -scale, scale);
        stack.translate(0, -ground, 0);
        draw(model, stack, out);
        stack.popPose();
    }

    private static void draw(ModelPart model, PoseStack stack, VertexConsumer out) {
        model.render(stack, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, GOLD_LIGHT);
    }
}
