package com.tarkrakov.tearsofink.client.pantheon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Baked once per renderer, in block-local coordinates. Never mutates the authored model. */
final class LegendMemoryMesh {
    private static final float PLANE_EPSILON = .0015f;
    private static final float SEPARATION = .003f;
    private static final float PARALLEL = .99999f;

    private record Vertex(Vector3f at, float u, float v, Vector3f normal) {}

    private record Face(List<Vertex> vertices, Vector3f normal, float plane, Vector3f min, Vector3f max) {
        static Face of(List<Vertex> vertices) {
            var normal = new Vector3f(vertices.getFirst().normal()).normalize();
            var min = new Vector3f(vertices.getFirst().at());
            var max = new Vector3f(min);
            for (var v : vertices) {
                min.min(v.at());
                max.max(v.at());
            }
            return new Face(List.copyOf(vertices), normal, normal.dot(vertices.getFirst().at()), min, max);
        }

        boolean overlaps(Face other) {
            if (normal.dot(other.normal) < PARALLEL || Math.abs(plane - other.plane) > PLANE_EPSILON)
                return false;
            return min.x <= other.max.x + PLANE_EPSILON && max.x + PLANE_EPSILON >= other.min.x
                    && min.y <= other.max.y + PLANE_EPSILON && max.y + PLANE_EPSILON >= other.min.y
                    && min.z <= other.max.z + PLANE_EPSILON && max.z + PLANE_EPSILON >= other.min.z;
        }
    }

    private record Surface(Face face, int priority) {}
    private final List<Surface> surfaces;

    private LegendMemoryMesh(List<Face> faces) {
        var result = new ArrayList<Surface>(faces.size());
        for (Face face : faces) {
            int priority = 0;
            for (Surface earlier : result)
                if (face.overlaps(earlier.face())) priority = Math.max(priority, earlier.priority() + 1);
            result.add(new Surface(face, priority));
        }
        surfaces = List.copyOf(result);
    }

    static LegendMemoryMesh bake(ModelPart root, float scale, double ground) {
        var pose = new PoseStack();
        pose.scale(-scale, -scale, scale);
        pose.translate(0, -ground, 0);
        var collector = new Collector();
        root.render(pose, collector, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xffffffff);
        collector.finishVertex();
        if (!collector.pending.isEmpty()) throw new IllegalStateException("Incomplete legend memory quad");
        return new LegendMemoryMesh(collector.faces);
    }

    void render(PoseStack stack, VertexConsumer out, int color) {
        var pose = stack.last();
        for (Surface surface : surfaces) {
            Face face = surface.face();
            float bias = surface.priority() * SEPARATION;
            for (Vertex v : face.vertices()) {
                var at = v.at();
                var n = v.normal();
                out.addVertex(pose, at.x + face.normal().x * bias, at.y + face.normal().y * bias,
                                at.z + face.normal().z * bias)
                        .setColor(color).setUv(v.u(), v.v())
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                        .setNormal(pose, n.x, n.y, n.z);
            }
        }
    }

    /** ModelPart emits four vertices per face, already transformed by the complete fixed pose. */
    private static final class Collector implements VertexConsumer {
        private final List<Face> faces = new ArrayList<>();
        private final List<Vertex> pending = new ArrayList<>(4);
        private Vector3f at;
        private Vector3f normal;
        private float u, v;

        @Override public VertexConsumer addVertex(float x, float y, float z) {
            finishVertex();
            at = new Vector3f(x, y, z);
            normal = new Vector3f(0, 1, 0);
            u = v = 0;
            return this;
        }

        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { this.u = u; this.v = v; return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) {
            normal = new Vector3f(x, y, z);
            return this;
        }

        private void finishVertex() {
            if (at == null) return;
            pending.add(new Vertex(at, u, v, normal));
            at = null;
            if (pending.size() == 4) {
                // Zero-area faces of flat decorative cubes need not enter the depth buffer.
                var a = new Vector3f(pending.get(1).at()).sub(pending.get(0).at());
                var b = new Vector3f(pending.get(2).at()).sub(pending.get(0).at());
                if (a.cross(b).lengthSquared() > 1e-14f) faces.add(Face.of(pending));
                pending.clear();
            }
        }
    }
}
