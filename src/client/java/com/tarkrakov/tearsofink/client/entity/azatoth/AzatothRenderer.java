package com.tarkrakov.tearsofink.client.entity.azatoth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tarkrakov.tearsofink.client.pantheon.BossAscensionHalo;
import com.mojang.math.Axis;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothEntity;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothFinale;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothGigaBeam;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothPose;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class AzatothRenderer extends EntityRenderer<AzatothEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(TearsOfInk.id("azatoth"), "main");
    private static final ResourceLocation TEXTURE = TearsOfInk.id("textures/entity/azatoth.png");
    private final AzatothRig rig;

    public static void register() {
        EntityModelLayerRegistry.registerModelLayer(LAYER, AzatothGeometry::createBodyLayer);
        EntityRendererRegistry.register(com.tarkrakov.tearsofink.entity.ModMobs.AZATOTH, AzatothRenderer::new);
        AzatothCrystalRenderer.register();
        AzatothAudio.register();
    }

    private AzatothRenderer(EntityRendererProvider.Context context) {
        super(context);
        rig = new AzatothRig(context.bakeLayer(LAYER));
        shadowRadius = .9f;
    }

    @Override public ResourceLocation getTextureLocation(AzatothEntity entity) { return TEXTURE; }

    @Override public boolean shouldRender(AzatothEntity boss, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(boss, frustum, x, y, z)
                || frustum.isVisible(boss.getBoundingBox().inflate(54, 14, 54));
    }

    @Override public void render(AzatothEntity boss, float yaw, float partial, PoseStack stack,
                                 MultiBufferSource buffers, int light) {
        var frame = boss.visualFrame();
        var state = frame.state();
        AzatothPose pose = frame.pose(partial);
        float time = frame.time(partial);
        float turn = Mth.rotLerp(partial, boss.yRotO, boss.getYRot());
        Vec3 origin = boss.getPosition(partial);
        int alpha = Math.round(255 * (1 - Mth.lerp(partial, frame.previous().getFloat("fade"), state.getFloat("fade"))));
        boolean floating = frame.clip().equals("applause") && state.contains("staff")
                && time >= AzatothFinale.RELEASE && time < AzatothFinale.CATCH;
        boolean planted = state.contains("giga_staff");
        rig.apply(pose);

        if (alpha > 0) {
            var consumers = buffers.getBuffer(alpha == 255 ? RenderType.entityCutoutNoCull(TEXTURE)
                    : RenderType.entityTranslucent(TEXTURE));
            ModelPart staff = rig.staff();
            staff.visible = !floating && !planted;
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(180 - turn));
            float s = AzatothPose.SCALE;
            stack.scale(-s, -s, s);
            stack.translate(0, -AzatothPose.GROUND_OFFSET, 0);
            rig.root().render(stack, consumers, light, OverlayTexture.NO_OVERLAY, alpha << 24 | 0xffffff);
            stack.popPose();
            if (floating || planted) {
                var grip = pose.staffFrame(origin, turn);
                AzatothPose.Staff world;
                if (planted) {
                    float age = frame.clock(partial) - state.getInt("giga_start");
                    var released = AzatothPose.Staff.read(state.getCompound("giga_release"));
                    var fixed = AzatothPose.Staff.read(state.getCompound("giga_staff"));
                    float plant = ease(age, AzatothGigaBeam.PLANT, AzatothGigaBeam.PLANTED);
                    float reach = ease(age, AzatothGigaBeam.REACH, AzatothGigaBeam.GRIP);
                    world = released.blend(fixed, plant).blend(grip, reach);
                } else world = AzatothFinale.floating(AzatothPose.Staff.read(state), grip, time);
                Vec3 offset = world.pivot().subtract(origin);
                stack.pushPose();
                stack.translate(offset.x, offset.y, offset.z);
                stack.mulPose(world.rotation());
                stack.scale(s, s, s);
                staff.visible = true;
                staff.setPos(0, 0, 0);
                staff.setRotation(0, 0, 0);
                staff.render(stack, consumers, light, OverlayTexture.NO_OVERLAY);
                stack.popPose();
            }
        }

        BossAscensionHalo.render(boss, boss.ascensionAuraStage(), alpha / 255f, partial, stack, buffers,
                entityRenderDispatcher.cameraOrientation());
        AzatothVisuals.render(frame, pose, origin, turn, partial, stack, buffers, entityRenderDispatcher.cameraOrientation());
        super.render(boss, yaw, partial, stack, buffers, light);
    }

    private static float ease(float age, int from, int to) {
        float progress = Mth.clamp((age - from) / (to - from), 0, 1);
        return progress * progress * (3 - 2 * progress);
    }
}
