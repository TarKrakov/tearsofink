package com.tarkrakov.tearsofink.client.entity.azatoth;

import static com.tarkrakov.tearsofink.entity.azatoth.AzatothTuning.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothPlayback;
import com.tarkrakov.tearsofink.entity.azatoth.AzatothPose;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class AzatothVisuals {
    private static final Vec3 UP = new Vec3(0, 1, 0), RIGHT = new Vec3(1, 0, 0), NORTH = new Vec3(0, 0, 1);
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    private final PoseStack.Pose matrix;
    private final MultiBufferSource buffers;
    private final Vec3 origin, cameraRight, cameraUp;
    private final float clock;

    static void render(AzatothPlayback.Frame frame, AzatothPose pose, Vec3 origin,
                       float yaw, float partial, PoseStack stack, MultiBufferSource buffers, Quaternionf camera) {
        var scene = new AzatothVisuals(stack.last(), buffers, origin, camera, frame.clock(partial));
        scene.draw(frame, pose, yaw, partial);
    }

    private AzatothVisuals(PoseStack.Pose matrix, MultiBufferSource buffers, Vec3 origin, Quaternionf camera, float clock) {
        this.matrix = matrix;
        this.buffers = buffers;
        this.origin = origin;
        cameraRight = new Vec3(camera.transform(new Vector3f(1, 0, 0)));
        cameraUp = new Vec3(camera.transform(new Vector3f(0, 1, 0)));
        this.clock = clock;
    }

    private void draw(AzatothPlayback.Frame frame, AzatothPose pose, float yaw, float partial) {
        CompoundTag state = frame.state();
        String phase = state.getString("phase"), clip = frame.clip();
        float time = frame.time(partial);
        Vec3 hand = pose.hand(origin, yaw), staff = pose.staff(origin, yaw);

        for (Tag item : list(state, "orbs")) {
            var orb = (CompoundTag) item;
            Vec3 previous = read(orb, "prev"), at = previous.lerp(read(orb, "at"), partial);
            Vec3 behind = read(orb, "at").subtract(previous).scale(-1);
            orb(at, .70, 1);
            for (int i = 1; i <= 3; i++)
                billboard("ink_mote", at.add(behind.scale(i * .48)), .29 - .05 * i, .6f - .12f * i);
        }

        for (Tag item : list(state, "zones")) {
            var zone = (CompoundTag) item;
            Vec3 at = read(zone, "at").add(0, .025, 0);
            float age = clock - zone.getInt("start");
            float fade = Math.min(ease((age + 1) / 4), ease((ZONE_TICKS - age) / 6));
            float warn = 0;
            for (int mark : ZONE_PULSES) {
                if (age >= mark - 9 && age < mark) {
                    warn = Math.max(warn, ease((age - mark + 9) / 9));
                    Vec3 start = read(zone, "hand");
                    float t = clamp((age - mark + 9) / 9);
                    int first = phase.equals("ASCENSION") || phase.equals("AIR") ? 0 : -1;
                    for (int i = first; i <= 1; i += 2) {
                        var flight = start.lerp(at.add(i * .45, .35, i * .38), t)
                                .add(0, .8 * Mth.sin(t * Mth.PI), 0);
                        orb(flight, .52, .78f);
                    }
                }
            }
            floor("void_fill", at, ZONE_RADIUS, -clock * .015f, (.56f + warn * .34f) * fade);
            floor("void_zone", at.add(0, .013, 0), ZONE_RADIUS, 0, .96f * fade);
            floor("magic_glyph", at.add(0, .025, 0), .78 + warn * .38, clock * .05f, warn * fade);
            for (int i = 0; i < 9; i++) {
                float rise = ((age + 26 + i * 7) % 26) / 26;
                float angle = i * 2.4f + rise * .28f;
                double radius = ZONE_RADIUS * (.28 + i % 3 * .23 + rise * .10);
                Vec3 mote = at.add(Mth.cos(angle) * radius, .12 + rise * (1.45 + .22 * (i % 3)),
                        Mth.sin(angle) * radius);
                billboard("ink_mote", mote, .34 - .17 * rise, fade * (.74f + warn * .22f)
                        * ease(rise * 9) * ease((1 - rise) * 3));
            }
        }

        for (Tag item : list(state, "flashes")) {
            var flash = (CompoundTag) item;
            float age = clamp((clock - flash.getInt("start") + 1) / flash.getInt("duration"));
            Vec3 at = read(flash, "at"), normal = read(flash, "normal");
            String texture = flash.getString("texture");
            double size = flash.getFloat("size") * (.6 + age * .53);
            if (texture.equals("repulse_wave")) {
                at = at.add(normal.scale(age * 2.4));
                face(texture, at, normal, size, size * .48, .92f * (1 - age));
            } else billboard(texture, at, size, 1 - age);
        }

        if (clip.equals("cast_projectile")) {
            for (float mark : ORB_MARKS) {
                float form = ease((time - mark + .38f) / .38f);
                if (time >= mark - .38f && time < mark) orb(hand, .25 + form * .47, form);
            }
        }
        if (clip.equals("cast_void") && !phase.equals("FINALE") && state.contains("marked") && time < VOID) {
            Vec3 at = read(state, "marked").add(0, .025, 0);
            floor("magic_glyph", at, .65 + .57 * ease(time / VOID), clock * .06f, .6f * ease((time - .36f) / .65f));
        }

        if (clip.equals("teleport") && state.contains("marked") && time < SNAP) {
            float open = ease(time / .48f) * ease((SNAP - time + .1f) / .24f);
            Vec3 at = read(state, "marked");
            for (Vec3 place : new Vec3[]{origin, at}) {
                place = new Vec3(place.x, FLOOR + .047, place.z);
                floor("magic_ring_outer", place, 2.3 * open, clock * .17f, .97f * open);
                floor("magic_ring_geometry", place.add(0, .013, 0), 1.94 * open, -clock * .12f, .78f * open);
            }
        }
        if (clip.equals("cast_repulse") && time < FLICK)
            billboard("ink_mote", hand, .38, .68f * ease(time / .4f));

        if (clip.startsWith("beam_") && !state.contains("giga_start")) {
            float level = clip.equals("beam_start") ? ease(time / 1.78f) : clip.equals("beam_end") ? 1 - ease(time / .46f) : 1;
            Vec3 from = state.contains("beam_from") ? frame.blendPoint("beam_from", partial) : staff;
            Vec3 toward = state.contains("beam_to") ? frame.blendPoint("beam_to", partial) : from.add(Vec3.directionFromRotation(0, yaw).scale(5));
            Vec3 direction = toward.subtract(from).normalize();
            face("magic_ring_outer", from.add(direction.scale(.24)), direction, 3 * level, 3 * level, level * .78f, clock * .055f);
            face("magic_ring_geometry", from.add(direction.scale(.38)), direction, 2.45 * level, 2.45 * level,
                    level * .8f, -clock * .085f);
            if (level > .58f)
                face("beam_cap", from, direction, 2 * level, 2 * level, level * .88f);
            if (state.contains("beam_to")) {
                boolean firing = clip.equals("beam_loop");
                if (firing || clip.equals("beam_end")) {
                    ribbon("beam_outer", from, toward, BEAM_RADIUS * level, level * .89f);
                    ribbon("beam_core", from, toward, .49 * level, level);
                    face("beam_cap", toward.subtract(direction.scale(.05)), direction, 2.1 * level, 2.1 * level, level * .75f);
                } else ribbon("beam_outer", from, toward, BEAM_RADIUS, level * .47f);
                groundTrace(from, toward, level * (firing ? .48f : .69f), BEAM_RADIUS);
            }
        }

        if (phase.equals("ASCENSION") || phase.equals("AIR") || phase.equals("LANDING")) {
            float fade = phase.equals("LANDING") ? 1 - ease(time / 1.25f) : 1;
            float build = phase.equals("ASCENSION") ? Math.max(0, time - CIRCLES) : 1.5f;
            float open = ease(build / .8f) * fade;
            floor("magic_circle_grand", new Vec3(origin.x, SKY_HEIGHT, origin.z),
                    12 * open, clock * .010f, .88f * open);
            for (int i = 1; i <= 3; i++) {
                float ring = ease((build - i * .19f) / .65f) * fade;
                Vec3 at = new Vec3(origin.x, SKY_HEIGHT - i * .21, origin.z);
                floor(i == 2 ? "magic_ring_geometry" : "magic_ring_outer", at,
                        (11 - i * 1.55) * ring, clock * (i % 2 == 0 ? .022f : -.025f), .58f * ring);
            }
            for (Tag item : list(state, "links")) {
                Vec3 point = read((CompoundTag) item, "at");
                ribbon("beam_outer", point, origin.add(0, 2.45, 0), .11, .38f * fade);
                billboard("ink_mote", point, .70 + .13 * Mth.sin(clock * .31f), .8f * fade);
            }
        }

        for (Tag item : list(state, "columns")) {
            var column = (CompoundTag) item;
            Vec3 at = read(column, "at");
            Vec3 top = read(column, "prev").lerp(at, partial);
            Vec3 bottom = read(column, "end").add(top.x - at.x, 0, top.z - at.z);
            float age = clock - state.getInt("columns_start");
            float warning = ease((age + 1) / 8);
            boolean firing = age >= COLUMN_WARNING;
            floor("magic_ring_outer", top, 1.75, clock * .10f, .84f * warning);
            floor("magic_ring_geometry", top.add(0, -.06, 0), 1.37, -clock * .16f, .8f * warning);
            floor("void_zone", bottom.add(0, .036, 0), COLUMN_RADIUS, 0, .94f * warning);
            ribbon("beam_outer", top, bottom, firing ? COLUMN_RADIUS : .22, warning * (firing ? .83f : .45f));
            if (firing) ribbon("beam_core", top, bottom, COLUMN_RADIUS * .48, .9f);
        }

        if (state.contains("giga_from")) {
            Vec3 from = read(state, "giga_from"), to = frame.blendPoint("giga_to", partial);
            Vec3 focus = read(state, "giga_focus");
            Vec3 direction = to.subtract(from).normalize();
            boolean firing = state.getBoolean("giga_firing");
            floor("magic_circle_grand", from.with(net.minecraft.core.Direction.Axis.Y, FLOOR + .055),
                    5.2, clock * .025f, .79f);
            ribbon("beam_outer", origin.add(0, 2.25, 0), focus, firing ? .45 : .16, firing ? .74f : .48f);
            ribbon("beam_outer", focus, from, firing ? .7 : .22, .76f);
            face("magic_ring_outer", from.add(direction.scale(.46)), direction, 6.1, 6.1, .95f, clock * .08f);
            face("magic_ring_geometry", from.add(direction.scale(.95)), direction, 5.35, 5.35, .9f, -clock * .12f);
            face("magic_glyph", from.add(direction.scale(1.37)), direction, 3.4, 3.4, .82f, clock * .18f);
            ribbon("beam_outer", from, to, GIGA_RADIUS, firing ? .96f : .37f);
            if (firing) ribbon("beam_core", from, to, GIGA_RADIUS * .57, 1);
            groundTrace(from, to, firing ? .78f : .9f, GIGA_RADIUS);
        }

        if (state.contains("portal")) {
            Vec3 at = read(state, "portal").add(0, 2.28, 0);
            Vec3 normal = read(state, "portal_normal");
            float open = clip.equals("cast_void") ? ease((time - VOID + .05f) / .43f) : 1 - .85f * ease((time - 1.38f) / .27f);
            face("portal", at, normal, 4.7 * open, 5.4 * open, open);
            face("magic_ring_geometry", at.add(normal.scale(.07)), normal, 4.2 * open, 4.65 * open, open * .52f, clock * .045f);
        }
    }

    /** Project the low part of the actual 3D capsule onto the floor, preserving its width. */
    private void groundTrace(Vec3 a, Vec3 b, float alpha, double radius) {
        if (alpha <= .01f || Math.min(a.y, b.y) > FLOOR + 2.6) return;
        Vec3 from = a;
        Vec3 to = b;
        if (a.y > FLOOR + 2.6) from = a.lerp(b, (a.y - FLOOR - 2.6) / (a.y - b.y));
        if (b.y > FLOOR + 2.6) to = b.lerp(a, (b.y - FLOOR - 2.6) / (b.y - a.y));
        from = new Vec3(from.x, FLOOR + .041, from.z);
        to = new Vec3(to.x, FLOOR + .041, to.z);
        Vec3 width = to.subtract(from).cross(UP).normalize().scale(radius);
        tiled("beam_outer", from, to, width, alpha);
    }

    private void orb(Vec3 at, double width, float alpha) {
        billboard("ink_orb_glow", at, width * 1.62, alpha * .69f);
        billboard("ink_orb", at, width, alpha);
    }

    private void floor(String texture, Vec3 at, double radius, float angle, float alpha) {
        sprite(texture, at, RIGHT.yRot(angle), NORTH.yRot(angle), radius * 2, radius * 2, alpha);
    }

    private void face(String texture, Vec3 at, Vec3 normal, double width, double height, float alpha) {
        face(texture, at, normal, width, height, alpha, 0);
    }

    private void face(String texture, Vec3 at, Vec3 normal, double width, double height, float alpha, float angle) {
        Vec3 side = normal.cross(UP).normalize();
        if (side.lengthSqr() < .001) side = RIGHT;
        Vec3 up = side.cross(normal).normalize();
        float c = Mth.cos(angle), s = Mth.sin(angle);
        sprite(texture, at, side.scale(c).add(up.scale(s)), up.scale(c).subtract(side.scale(s)), width, height, alpha);
    }

    private void billboard(String texture, Vec3 at, double width, float alpha) {
        sprite(texture, at, cameraRight, cameraUp, width, width, alpha);
    }

    private void sprite(String texture, Vec3 at, Vec3 right, Vec3 up, double width, double height, float alpha) {
        if (alpha <= .01f || width <= .01 || height <= .01) return;
        Vec3 x = right.scale(width * .5), y = up.scale(height * .5);
        var out = consumers(texture);
        Vec3 n = right.cross(up).normalize();
        vertex(out, at.subtract(x).subtract(y), 0, 1, alpha, n);
        vertex(out, at.add(x).subtract(y), 1, 1, alpha, n);
        vertex(out, at.add(x).add(y), 1, 0, alpha, n);
        vertex(out, at.subtract(x).add(y), 0, 0, alpha, n);
    }

    private void ribbon(String texture, Vec3 start, Vec3 end, double radius, float alpha) {
        if (alpha <= .01f || radius <= .01) return;
        Vec3 dir = end.subtract(start).normalize();
        Vec3 side = dir.cross(UP).normalize();
        if (side.lengthSqr() < .001) side = RIGHT;
        Vec3 up = side.cross(dir).normalize();
        for (int i = 0; i < 3; i++) {
            double angle = i * Math.PI / 3;
            Vec3 across = side.scale(Math.cos(angle) * radius).add(up.scale(Math.sin(angle) * radius));
            tiled(texture, start, end, across, alpha);
        }
    }

    private void tiled(String texture, Vec3 start, Vec3 end, Vec3 across, float alpha) {
        double length = start.distanceTo(end);
        if (length < .025 || across.lengthSqr() < 1e-5) return;
        var out = consumers(texture);
        Vec3 span = end.subtract(start).normalize();
        Vec3 normal = span.cross(across).normalize();
        float u = (clock * -.042f) % 1;
        if (u < 0) u++;
        for (double offset = 0; offset < length - 1e-5;) {
            double step = Math.min(length - offset, (1 - u) * 2.7);
            float next = u + (float) (step / 2.7);
            Vec3 a = start.add(span.scale(offset)), b = start.add(span.scale(offset + step));
            vertex(out, a.add(across), u, 0, alpha, normal);
            vertex(out, a.subtract(across), u, 1, alpha, normal);
            vertex(out, b.subtract(across), next, 1, alpha, normal);
            vertex(out, b.add(across), next, 0, alpha, normal);
            offset += step;
            u = 0;
        }
    }

    private VertexConsumer consumers(String texture) {
        ResourceLocation path = TEXTURES.computeIfAbsent(texture,
                name -> TearsOfInk.id("textures/effect/azatoth/" + name + ".png"));
        return buffers.getBuffer(RenderType.entityTranslucent(path));
    }

    private void vertex(VertexConsumer out, Vec3 position, float u, float v, float alpha, Vec3 n) {
        Vec3 at = position.subtract(origin);
        out.addVertex(matrix, (float) at.x, (float) at.y, (float) at.z)
                .setColor(255, 255, 255, Math.round(255 * clamp(alpha))).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(matrix, (float) n.x, (float) n.y, (float) n.z);
    }

    private static ListTag list(CompoundTag state, String key) { return state.getList(key, Tag.TAG_COMPOUND); }
    private static Vec3 read(CompoundTag state, String key) { return AzatothPlayback.read(state, key); }
    private static float clamp(float value) { return Mth.clamp(value, 0, 1); }
    private static float ease(float value) {
        float t = clamp(value);
        return t * t * (3 - 2 * t);
    }
}
