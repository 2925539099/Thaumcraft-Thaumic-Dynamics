package com.mysterydynamics.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** 从神秘时代 LegacyBlockEntityRenderHelper 提取的立方体绘制工具，UV 布局与原版一致。 */
final class MatrixHubRenderHelper {

    private MatrixHubRenderHelper() {
    }

    static void renderBox(VertexConsumer consumer, PoseStack.Pose pose,
                          float minX, float minY, float minZ,
                          float maxX, float maxY, float maxZ,
                          int texU, int texV, int width, int height, int depth,
                          float textureWidth, float textureHeight, int packedLight) {
        renderBox(consumer, pose, minX, minY, minZ, maxX, maxY, maxZ,
                texU, texV, width, height, depth, textureWidth, textureHeight, packedLight, 255);
    }

    static void renderBox(VertexConsumer consumer, PoseStack.Pose pose,
                          float minX, float minY, float minZ,
                          float maxX, float maxY, float maxZ,
                          int texU, int texV, int width, int height, int depth,
                          float textureWidth, float textureHeight, int packedLight, int alpha) {
        renderBox(consumer, pose, minX, minY, minZ, maxX, maxY, maxZ,
                texU, texV, width, height, depth, textureWidth, textureHeight,
                packedLight, 255, 255, 255, alpha);
    }

    static void renderBox(VertexConsumer consumer, PoseStack.Pose pose,
                          float minX, float minY, float minZ,
                          float maxX, float maxY, float maxZ,
                          int texU, int texV, int width, int height, int depth,
                          float textureWidth, float textureHeight, int packedLight,
                          int red, int green, int blue, int alpha) {
        Point p7 = new Point(minX, minY, minZ);
        Point p0 = new Point(maxX, minY, minZ);
        Point p1 = new Point(maxX, maxY, minZ);
        Point p2 = new Point(minX, maxY, minZ);
        Point p3 = new Point(minX, minY, maxZ);
        Point p4 = new Point(maxX, minY, maxZ);
        Point p5 = new Point(maxX, maxY, maxZ);
        Point p6 = new Point(minX, maxY, maxZ);

        face(consumer, pose, p4, p0, p1, p5,
                texU + depth + width, texV + depth,
                texU + depth + width + depth, texV + depth + height,
                textureWidth, textureHeight, packedLight, red, green, blue, alpha);
        face(consumer, pose, p7, p3, p6, p2,
                texU, texV + depth,
                texU + depth, texV + depth + height,
                textureWidth, textureHeight, packedLight, red, green, blue, alpha);
        face(consumer, pose, p4, p3, p7, p0,
                texU + depth, texV,
                texU + depth + width, texV + depth,
                textureWidth, textureHeight, packedLight, red, green, blue, alpha);
        face(consumer, pose, p1, p2, p6, p5,
                texU + depth + width, texV + depth,
                texU + depth + width + width, texV,
                textureWidth, textureHeight, packedLight, red, green, blue, alpha);
        face(consumer, pose, p0, p7, p2, p1,
                texU + depth, texV + depth,
                texU + depth + width, texV + depth + height,
                textureWidth, textureHeight, packedLight, red, green, blue, alpha);
        face(consumer, pose, p3, p4, p5, p6,
                texU + depth + width + depth, texV + depth,
                texU + depth + width + depth + width, texV + depth + height,
                textureWidth, textureHeight, packedLight, red, green, blue, alpha);
    }

    private static void face(VertexConsumer consumer, PoseStack.Pose pose,
                             Point p0, Point p1, Point p2, Point p3,
                             float minU, float minV, float maxU, float maxV,
                             float textureWidth, float textureHeight, int packedLight,
                             int red, int green, int blue, int alpha) {
        Vertex[] vertices = new Vertex[]{
                new Vertex(p0, maxU / textureWidth, minV / textureHeight),
                new Vertex(p1, minU / textureWidth, minV / textureHeight),
                new Vertex(p2, minU / textureWidth, maxV / textureHeight),
                new Vertex(p3, maxU / textureWidth, maxV / textureHeight)
        };
        Point a = vertices[0].point;
        Point b = vertices[1].point;
        Point c = vertices[2].point;
        Point normal = b.subtract(c).cross(b.subtract(a)).normalized();
        for (Vertex vertex : vertices) {
            consumer.addVertex(pose, vertex.point.x, vertex.point.y, vertex.point.z)
                    .setColor(red, green, blue, alpha)
                    .setUv(vertex.u, vertex.v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(packedLight)
                    .setNormal(pose, normal.x, normal.y, normal.z);
        }
    }

    private record Point(float x, float y, float z) {
        Point subtract(Point other) {
            return new Point(x - other.x, y - other.y, z - other.z);
        }

        Point cross(Point other) {
            return new Point(y * other.z - z * other.y,
                    z * other.x - x * other.z,
                    x * other.y - y * other.x);
        }

        Point normalized() {
            float length = Mth.sqrt(x * x + y * y + z * z);
            return length < 1.0E-6F ? new Point(0.0F, 1.0F, 0.0F)
                    : new Point(x / length, y / length, z / length);
        }
    }

    private record Vertex(Point point, float u, float v) {
    }
}
