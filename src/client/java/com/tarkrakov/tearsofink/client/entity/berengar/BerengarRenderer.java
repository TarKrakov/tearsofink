package com.tarkrakov.tearsofink.client.entity.berengar;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tarkrakov.tearsofink.client.pantheon.BossAscensionHalo;
import com.tarkrakov.tearsofink.pantheon.BossAscensionAura;
import com.mojang.math.Axis;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.entity.berengar.BerengarEntity;
import com.tarkrakov.tearsofink.entity.berengar.BerengarTuning;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class BerengarRenderer extends EntityRenderer<BerengarEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(TearsOfInk.id("berengar"), "main");
    private static final ResourceLocation BASE = TearsOfInk.id("textures/entity/berengar_texture.png");
    private final BerengarModel model;

    public BerengarRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new BerengarModel(context.bakeLayer(LAYER));
        shadowRadius = 1.15f;
    }

    public static LayerDefinition layer() { return BerengarModel.layer(); }

    @Override public ResourceLocation getTextureLocation(BerengarEntity boss) {
        return texture(boss.phaseTwo());
    }

    private static ResourceLocation texture(boolean phaseTwo) {
        return phaseTwo ? BerengarPhaseTwoVisuals.PHASE_TWO_TEXTURE : BASE;
    }

    @Override public boolean shouldRender(BerengarEntity boss, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(boss, frustum, x, y, z)
                || frustum.isVisible(boss.getBoundingBox().inflate(26, 6, 26));
    }

    @Override public void render(BerengarEntity boss, float yaw, float partial, PoseStack stack,
                                 MultiBufferSource buffers, int light) {
        var frame = boss.visualFrame(partial);
        var effects = frame.effects();
        var swords = effects.getList("swords", Tag.TAG_COMPOUND);
        var texture = texture(frame.phaseTwo());
        float time = frame.time();
        float darken = frame.clip().equals("death") ? Mth.clamp((time - 6.62f) / 1.28f, 0, 1) : 0;
        int color = Mth.floor(Mth.lerp(darken, 255, 18));
        int alpha = frame.clip().equals("death") ? Mth.floor(255 * Mth.clamp((8.65f - time) / .72f, 0, 1)) : 255;
        float scale = BerengarTuning.SCALE;
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, boss.yRotO, boss.getYRot())));
        stack.scale(-scale, -scale, scale);
        stack.translate(0, -1.5, 0);
        model.apply(frame.pose(), !swords.isEmpty());
        if (alpha > 0) model.root().render(stack, buffers.getBuffer(alpha == 255
                        ? RenderType.entityCutoutNoCull(texture) : RenderType.entityTranslucent(texture)),
                light, OverlayTexture.NO_OVERLAY, alpha << 24 | color << 16 | color << 8 | color);
        stack.popPose();

        Vec3 base = boss.getPosition(partial);
        if (effects.contains("burst", Tag.TAG_COMPOUND)) {
            stack.pushPose();
            Vec3 origin = BerengarEntity.readVec(effects, "burst");
            translate(stack, origin.subtract(base));
            BerengarPhaseTwoVisuals.renderBurst(stack, buffers, BerengarTuning.EMPOWER_RADIUS_VISUAL,
                    (effects.getInt("burstAge") + partial) / 28, worldLight(boss, origin));
            stack.popPose();
        }
        var slams = effects.getList("slams", Tag.TAG_COMPOUND);
        for (int i = 0; i < slams.size(); i++) {
            var slam = slams.getCompound(i);
            Vec3 origin = BerengarEntity.readVec(slam, "origin");
            stack.pushPose();
            translate(stack, origin.subtract(base));
            BerengarPhaseTwoVisuals.renderBurst(stack, buffers, slam.getFloat("radius"),
                    (slam.getInt("ticks") + partial) / 28, worldLight(boss, origin));
            stack.popPose();
        }
        var slashes = effects.getList("slashes", Tag.TAG_COMPOUND);
        for (int i = 0; i < slashes.size(); i++) {
            var slash = slashes.getCompound(i);
            Vec3 direction = BerengarEntity.readVec(slash, "direction");
            double distance = (slash.getInt("ticks") + partial) * BerengarTuning.INK_SPEED;
            Vec3 origin = BerengarEntity.readVec(slash, "origin").add(direction.scale(distance));
            stack.pushPose();
            translate(stack, origin.subtract(base));
            BerengarPhaseTwoVisuals.renderSlash(stack, buffers, direction,
                    BerengarPhaseTwoVisuals.Strike.values()[slash.getInt("kind")], BerengarTuning.SLASH_SIZE,
                    (float)(distance / slash.getDouble("range")), worldLight(boss, origin));
            stack.popPose();
        }
        for (int i = 0; i < swords.size(); i++) {
            var sword = swords.getCompound(i);
            Vec3 at = BerengarEntity.readVec(sword, "last").lerp(BerengarEntity.readVec(sword, "at"), partial);
            stack.pushPose();
            translate(stack, at.subtract(base));
            Quaternionf from = new Quaternionf(sword.getFloat("px"), sword.getFloat("py"),
                    sword.getFloat("pz"), sword.getFloat("pw"));
            stack.mulPose(from.slerp(new Quaternionf(sword.getFloat("qx"), sword.getFloat("qy"),
                    sword.getFloat("qz"), sword.getFloat("qw")), partial));
            stack.scale(scale, scale, scale);
            stack.translate(0, 0, 1.5);
            model.renderSword(sword.getBoolean("left"), stack,
                    buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), worldLight(boss, at));
            stack.popPose();
        }
        BossAscensionHalo.render(boss, boss.ascensionAuraStage(),
                frame.clip().equals("death") ? BossAscensionAura.berengarFinale(time) : 1,
                partial, stack, buffers, entityRenderDispatcher.cameraOrientation());
        super.render(boss, yaw, partial, stack, buffers, light);
    }

    private static int worldLight(BerengarEntity boss, Vec3 point) {
        return LevelRenderer.getLightColor(boss.level(), BlockPos.containing(point));
    }

    private static void translate(PoseStack stack, Vec3 offset) { stack.translate(offset.x, offset.y, offset.z); }
}
