package com.gravityfruit.mod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Procedural icospheres and rings. The emissive render type draws quads, so triangles repeat a corner. */
public final class CelestialMesh {
    public static final List<Vector3f[]> COARSE = build(1);
    public static final List<Vector3f[]> FINE = build(2);

    private static List<Vector3f[]> build(int subdivisions) {
        float t = (float) ((1 + Math.sqrt(5)) / 2);
        float[][] p = {{-1, t, 0}, {1, t, 0}, {-1, -t, 0}, {1, -t, 0}, {0, -1, t}, {0, 1, t},
                {0, -1, -t}, {0, 1, -t}, {t, 0, -1}, {t, 0, 1}, {-t, 0, -1}, {-t, 0, 1}};
        int[][] f = {{0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11}, {1, 5, 9}, {5, 11, 4},
                {11, 10, 2}, {10, 7, 6}, {7, 1, 8}, {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
                {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}};
        List<Vector3f[]> faces = new ArrayList<>();
        for (int[] face : f) {
            Vector3f[] tri = new Vector3f[3];
            for (int i = 0; i < 3; i++) {
                float[] v = p[face[i]];
                tri[i] = new Vector3f(v[0], v[1], v[2]).normalize();
            }
            faces.add(tri);
        }
        for (int s = 0; s < subdivisions; s++) {
            List<Vector3f[]> next = new ArrayList<>();
            for (Vector3f[] tri : faces) {
                Vector3f ab = middle(tri[0], tri[1]);
                Vector3f bc = middle(tri[1], tri[2]);
                Vector3f ca = middle(tri[2], tri[0]);
                next.add(new Vector3f[]{tri[0], ab, ca});
                next.add(new Vector3f[]{tri[1], bc, ab});
                next.add(new Vector3f[]{tri[2], ca, bc});
                next.add(new Vector3f[]{ab, bc, ca});
            }
            faces = next;
        }
        return faces;
    }

    private static Vector3f middle(Vector3f a, Vector3f b) {
        return new Vector3f(a).add(b).normalize();
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z,
                               float u, float v, int r, int g, int b, int a) {
        consumer.vertex(pose.pose(), x, y, z).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
    }

    /** Pushes a corner in or out depending only on its position, so shared corners stay joined. */
    private static Vector3f displaced(Vector3f p, float radius, float jagged) {
        float noise = Mth.sin(p.x * 12.9898f + p.y * 78.233f + p.z * 37.719f) * 43758.547f;
        noise -= Mth.floor(noise);
        return new Vector3f(p).mul(radius * (1 + jagged * (noise - 0.5f)));
    }

    public static void sphere(VertexConsumer consumer, PoseStack stack, float radius, float jagged,
                              int rgb, int alpha, boolean dome) {
        PoseStack.Pose pose = stack.last();
        for (Vector3f[] tri : jagged > 0 || radius < 2 ? COARSE : FINE) {
            float height = (tri[0].y + tri[1].y + tri[2].y) / 3;
            if (dome && height < -0.2f) continue;
            float shade = 0.7f + 0.3f * height;
            int r = (int) (((rgb >> 16) & 255) * shade);
            int g = (int) (((rgb >> 8) & 255) * shade);
            int b = (int) ((rgb & 255) * shade);
            for (int i = 0; i < 4; i++) {
                Vector3f p = displaced(tri[Math.min(i, 2)], radius, jagged);
                vertex(consumer, pose, p.x, p.y, p.z, i == 1 ? 1 : 0, i >= 2 ? 1 : 0, r, g, b, alpha);
            }
        }
    }

    /** Thin ribbons along triangle edges: the geodesic frame, or "fractures" when only some are drawn. */
    public static void edges(VertexConsumer consumer, PoseStack stack, float radius, float width, int rgb,
                             int every, boolean dome) {
        PoseStack.Pose pose = stack.last();
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        int index = 0;
        for (Vector3f[] tri : COARSE) {
            if (dome && (tri[0].y + tri[1].y + tri[2].y) / 3 < -0.2f) continue;
            for (int i = 0; i < 3; i++) {
                if (index++ % every != 0) continue;
                Vector3f a = new Vector3f(tri[i]).mul(radius);
                Vector3f c = new Vector3f(tri[(i + 1) % 3]).mul(radius);
                Vector3f side = new Vector3f(c).sub(a).cross(a).normalize().mul(width);
                vertex(consumer, pose, a.x, a.y, a.z, 0, 0, r, g, b, 230);
                vertex(consumer, pose, c.x, c.y, c.z, 1, 0, r, g, b, 230);
                vertex(consumer, pose, c.x + side.x, c.y + side.y, c.z + side.z, 1, 1, r, g, b, 230);
                vertex(consumer, pose, a.x + side.x, a.y + side.y, a.z + side.z, 0, 1, r, g, b, 230);
            }
        }
    }

    /** A curved blade: thick in the middle, pointed at both ends. */
    public static void crescent(VertexConsumer consumer, PoseStack stack, float radius, float width, int rgb, int alpha) {
        PoseStack.Pose pose = stack.last();
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        for (int i = 0; i < 16; i++) {
            float a = Mth.PI * 1.2f * i / 16;
            float c = Mth.PI * 1.2f * (i + 1) / 16;
            float wa = radius - width * Mth.sin(Mth.PI * i / 16);
            float wc = radius - width * Mth.sin(Mth.PI * (i + 1) / 16);
            vertex(consumer, pose, Mth.cos(a) * wa, 0, Mth.sin(a) * wa, 0, 0, r, g, b, alpha);
            vertex(consumer, pose, Mth.cos(a) * radius, 0, Mth.sin(a) * radius, 1, 0, r, g, b, alpha);
            vertex(consumer, pose, Mth.cos(c) * radius, 0, Mth.sin(c) * radius, 1, 1, r, g, b, alpha);
            vertex(consumer, pose, Mth.cos(c) * wc, 0, Mth.sin(c) * wc, 0, 1, r, g, b, alpha);
        }
    }

    /** A ribbon between two points that thins out toward the end. */
    public static void beam(VertexConsumer consumer, PoseStack stack, Vector3f a, Vector3f c, float width,
                            int rgb, int alpha) {
        PoseStack.Pose pose = stack.last();
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        Vector3f direction = new Vector3f(c).sub(a);
        for (Vector3f axis : new Vector3f[]{new Vector3f(0, 1, 0), new Vector3f(1, 0, 0)}) {
            Vector3f side = new Vector3f(direction).cross(axis);
            if (side.lengthSquared() < 1.0E-6f) continue;
            side.normalize().mul(width);
            vertex(consumer, pose, a.x - side.x, a.y - side.y, a.z - side.z, 0, 0, r, g, b, alpha);
            vertex(consumer, pose, a.x + side.x, a.y + side.y, a.z + side.z, 1, 0, r, g, b, alpha);
            vertex(consumer, pose, c.x, c.y, c.z, 1, 1, r, g, b, 0);
            vertex(consumer, pose, c.x, c.y, c.z, 0, 1, r, g, b, 0);
        }
    }

    public static void ring(VertexConsumer consumer, PoseStack stack, float inner, float outer, int rgb, int alpha) {
        PoseStack.Pose pose = stack.last();
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        for (int i = 0; i < 24; i++) {
            float a = Mth.TWO_PI * i / 24;
            float c = Mth.TWO_PI * (i + 1) / 24;
            vertex(consumer, pose, Mth.cos(a) * inner, 0, Mth.sin(a) * inner, 0, 0, r, g, b, alpha);
            vertex(consumer, pose, Mth.cos(a) * outer, 0, Mth.sin(a) * outer, 1, 0, r, g, b, alpha);
            vertex(consumer, pose, Mth.cos(c) * outer, 0, Mth.sin(c) * outer, 1, 1, r, g, b, alpha);
            vertex(consumer, pose, Mth.cos(c) * inner, 0, Mth.sin(c) * inner, 0, 1, r, g, b, alpha);
        }
    }

    private CelestialMesh() {}
}
