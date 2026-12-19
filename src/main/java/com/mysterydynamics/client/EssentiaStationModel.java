package com.mysterydynamics.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import com.mysterydynamics.MysteryDynamics;
import com.mysterydynamics.block.EssentiaIntegrationBlockEntity;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * 源质集成存储站的方块模型：把 3×3×3 的整座模型按格切开，每个站方块只画自己那一格，画面进区块网格。
 *
 * <p>以前由控制器每帧重画全部 1428 个四边形并按透明度重新排序。模型是静止的，切开后每帧不再有开销，
 * 视锥剔除、光照、半透明排序都由区块渲染负责。</p>
 */
public final class EssentiaStationModel implements IDynamicBakedModel {

    public static final ResourceLocation LOADER =
            ResourceLocation.fromNamespaceAndPath(MysteryDynamics.MODID, "essentia_station");
    private static final ChunkRenderTypeSet LAYERS =
            ChunkRenderTypeSet.of(RenderType.cutoutMipped(), RenderType.translucent());
    private static final float CELL = 16.0F;

    /** 模型单位（1/16 格）的顶点，原点在底层中心方块的西北下角；uv 为 0~16。 */
    private record Vertex(float[] at, float u, float v) {
    }

    private record Face(Direction normal, Vertex[] vertices, String texture) {
    }

    /** 一格的四边形：贴着整座站外表面的按朝向存，能被旁边的实心方块挡掉；其余存在 null 朝向。 */
    private static final class Part {
        private final List<List<BakedQuad>> cutout = lists();
        private final List<List<BakedQuad>> translucent = lists();

        private static List<List<BakedQuad>> lists() {
            List<List<BakedQuad>> lists = new ArrayList<>(7);
            for (int i = 0; i < 7; i++) {
                lists.add(new ArrayList<>());
            }
            return lists;
        }

        private static int index(Direction side) {
            return side == null ? 6 : side.ordinal();
        }
    }

    private final Part[] parts;
    private final TextureAtlasSprite particle;
    private final ItemOverrides overrides;

    private EssentiaStationModel(Part[] parts, TextureAtlasSprite particle, ItemOverrides overrides) {
        this.parts = parts;
        this.particle = particle;
        this.overrides = overrides;
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data,
                                    RenderType layer) {
        Integer index = data.get(EssentiaIntegrationBlockEntity.PART);
        if (index == null || index < 0 || index >= parts.length) {
            return List.of();
        }
        Part part = parts[index];
        int key = Part.index(side);
        if (layer == RenderType.cutoutMipped()) {
            return part.cutout.get(key);
        }
        if (layer == RenderType.translucent()) {
            return part.translucent.get(key);
        }
        if (layer != null) {
            return List.of();
        }
        // 挖掘裂纹不分层
        List<BakedQuad> all = new ArrayList<>(part.cutout.get(key));
        all.addAll(part.translucent.get(key));
        return all;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        return data.has(EssentiaIntegrationBlockEntity.PART) ? LAYERS : ChunkRenderTypeSet.none();
    }

    @Override
    public boolean useAmbientOcclusion() {
        return false;
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return particle;
    }

    @Override
    public ItemOverrides getOverrides() {
        return overrides;
    }

    /** 模型 JSON 里 {@code "loader": "mystery_dynamics:essentia_station"} 对应的读取器。 */
    public static final class Loader implements IGeometryLoader<Geometry> {
        @Override
        public Geometry read(JsonObject root, JsonDeserializationContext context) {
            List<Face> faces = new ArrayList<>();
            for (JsonElement element : root.getAsJsonArray("elements")) {
                JsonObject object = element.getAsJsonObject();
                float[] from = floats(object.getAsJsonArray("from"));
                float[] to = floats(object.getAsJsonArray("to"));
                // 模型坐标 -16..32；最低点 -16 对应控制器所在的底层
                from[1] += CELL;
                to[1] += CELL;
                for (var entry : object.getAsJsonObject("faces").entrySet()) {
                    JsonObject face = entry.getValue().getAsJsonObject();
                    String texture = face.get("texture").getAsString();
                    float[] uv = face.has("uv") ? floats(face.getAsJsonArray("uv")) : new float[]{0, 0, 16, 16};
                    int turns = face.has("rotation") ? face.get("rotation").getAsInt() / 90 : 0;
                    faces.add(face(Direction.byName(entry.getKey()), from, to, uv, turns,
                            texture.startsWith("#") ? texture.substring(1) : texture));
                }
            }
            return new Geometry(faces);
        }

        private static float[] floats(JsonArray array) {
            float[] values = new float[array.size()];
            for (int i = 0; i < values.length; i++) {
                values[i] = array.get(i).getAsFloat();
            }
            return values;
        }

        private static Face face(Direction direction, float[] from, float[] to, float[] uv, int turns,
                                 String texture) {
            float x1 = from[0], y1 = from[1], z1 = from[2];
            float x2 = to[0], y2 = to[1], z2 = to[2];
            float[][] corners = switch (direction) {
                case NORTH -> new float[][]{{x2, y2, z1}, {x2, y1, z1}, {x1, y1, z1}, {x1, y2, z1}};
                case SOUTH -> new float[][]{{x1, y2, z2}, {x1, y1, z2}, {x2, y1, z2}, {x2, y2, z2}};
                case WEST -> new float[][]{{x1, y2, z1}, {x1, y1, z1}, {x1, y1, z2}, {x1, y2, z2}};
                case EAST -> new float[][]{{x2, y2, z2}, {x2, y1, z2}, {x2, y1, z1}, {x2, y2, z1}};
                case UP -> new float[][]{{x1, y2, z1}, {x1, y2, z2}, {x2, y2, z2}, {x2, y2, z1}};
                case DOWN -> new float[][]{{x1, y1, z1}, {x2, y1, z1}, {x2, y1, z2}, {x1, y1, z2}};
            };
            float[][] uvs = {{uv[0], uv[1]}, {uv[0], uv[3]}, {uv[2], uv[3]}, {uv[2], uv[1]}};
            Vertex[] vertices = new Vertex[4];
            for (int i = 0; i < 4; i++) {
                float[] at = uvs[(i + turns) & 3];
                vertices[i] = new Vertex(corners[i], at[0], at[1]);
            }
            return new Face(direction, vertices, texture);
        }
    }

    public record Geometry(List<Face> faces) implements IUnbakedGeometry<Geometry> {

        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                               Function<Material, TextureAtlasSprite> sprites, ModelState state,
                               ItemOverrides overrides) {
            Part[] parts = new Part[4 * EssentiaIntegrationBlockEntity.PARTS];
            for (int i = 0; i < parts.length; i++) {
                parts[i] = new Part();
            }
            QuadBakingVertexConsumer buffer = new QuadBakingVertexConsumer();
            for (Face face : faces) {
                if (!context.hasMaterial(face.texture())) {
                    continue;
                }
                TextureAtlasSprite sprite = sprites.apply(context.getMaterial(face.texture()));
                for (int rotation = 0; rotation < 4; rotation++) {
                    cut(rotate(face, rotation), rotation, sprite, buffer, parts);
                }
            }
            return new EssentiaStationModel(parts, sprites.apply(context.getMaterial("particle")), overrides);
        }

        /** 绕中心方块的竖直轴转，方向与 {@code EssentiaIntegrationStructure} 的旋转一致。 */
        private static Face rotate(Face face, int rotation) {
            Direction normal = face.normal();
            Vertex[] vertices = face.vertices().clone();
            for (int turn = 0; turn < rotation; turn++) {
                if (normal.getAxis().isHorizontal()) {
                    normal = normal.getCounterClockWise();
                }
                for (int i = 0; i < 4; i++) {
                    float[] at = vertices[i].at();
                    vertices[i] = new Vertex(new float[]{at[2], at[1], CELL - at[0]}, vertices[i].u(),
                            vertices[i].v());
                }
            }
            return new Face(normal, vertices, face.texture());
        }

        /** 沿格线切开一个面，每一块交给它所在的格。 */
        private static void cut(Face face, int rotation, TextureAtlasSprite sprite,
                                QuadBakingVertexConsumer buffer, Part[] parts) {
            int[] first = new int[3];
            int[] last = new int[3];
            int flat = face.normal().getAxis().ordinal();
            for (int axis = 0; axis < 3; axis++) {
                float min = Float.MAX_VALUE;
                float max = -Float.MAX_VALUE;
                for (Vertex vertex : face.vertices()) {
                    min = Math.min(min, vertex.at()[axis]);
                    max = Math.max(max, vertex.at()[axis]);
                }
                first[axis] = (int) Math.floor(min / CELL);
                last[axis] = (int) Math.ceil(max / CELL) - 1;
                if (axis == flat) {
                    // 面正好在格线上时，归它背后的那一格
                    first[axis] = last[axis] = face.normal().getAxisDirection() == Direction.AxisDirection.POSITIVE
                            ? last[axis] : first[axis];
                } else if (max <= min) {
                    return;
                }
            }
            for (int x = first[0]; x <= last[0]; x++) {
                for (int y = first[1]; y <= last[1]; y++) {
                    for (int z = first[2]; z <= last[2]; z++) {
                        int part = EssentiaIntegrationBlockEntity.partIndex(rotation, x, y, z);
                        if (part >= 0) {
                            add(parts[part], face, new int[]{x, y, z}, flat, sprite, buffer);
                        }
                    }
                }
            }
        }

        private static void add(Part part, Face face, int[] cell, int flat, TextureAtlasSprite sprite,
                                QuadBakingVertexConsumer buffer) {
            Vertex[] vertices = face.vertices();
            for (int axis = 0; axis < 3; axis++) {
                if (axis != flat) {
                    vertices = clip(vertices, axis, cell[axis] * CELL, (cell[axis] + 1) * CELL);
                }
            }
            int alpha = alpha(vertices, sprite);
            if (alpha == 0) {
                return;
            }
            Direction normal = face.normal();
            buffer.setSprite(sprite);
            buffer.setDirection(normal);
            // 与原来的绘制一致：不按朝向压暗
            buffer.setShade(false);
            buffer.setHasAmbientOcclusion(false);
            buffer.setTintIndex(-1);
            for (Vertex vertex : vertices) {
                float[] at = vertex.at();
                buffer.addVertex((at[0] - cell[0] * CELL) / CELL, (at[1] - cell[1] * CELL) / CELL,
                                (at[2] - cell[2] * CELL) / CELL)
                        .setColor(255, 255, 255, 255)
                        .setUv(sprite.getU(vertex.u() / 16.0F), sprite.getV(vertex.v() / 16.0F))
                        .setUv2(0, 0)
                        .setNormal(normal.getStepX(), normal.getStepY(), normal.getStepZ());
            }
            float plane = vertices[0].at()[flat];
            boolean outside = normal.getAxis().isVertical() ? plane == 0.0F || plane == 3 * CELL
                    : plane == -CELL || plane == 2 * CELL;
            (alpha == 1 ? part.translucent : part.cutout).get(Part.index(outside ? normal : null))
                    .add(buffer.bakeQuad());
        }

        /** 把矩形夹到一条轴的 [low, high] 内，贴图坐标按比例跟着走。 */
        private static Vertex[] clip(Vertex[] corners, int axis, float low, float high) {
            Vertex[] clipped = new Vertex[4];
            for (int i = 0; i < 4; i++) {
                Vertex corner = corners[i];
                float from = corner.at()[axis];
                float to = Math.max(low, Math.min(high, from));
                if (to != from) {
                    Vertex next = corners[(i + 1) & 3];
                    Vertex other = next.at()[axis] != from ? next : corners[(i + 3) & 3];
                    float part = (to - from) / (other.at()[axis] - from);
                    float[] at = corner.at().clone();
                    at[axis] = to;
                    corner = new Vertex(at, corner.u() + (other.u() - corner.u()) * part,
                            corner.v() + (other.v() - corner.v()) * part);
                }
                clipped[i] = corner;
            }
            return clipped;
        }

        /** 这一块用到的贴图：0 全透明（不用画），1 有半透明像素，2 只有透明和不透明像素。 */
        private static int alpha(Vertex[] vertices, TextureAtlasSprite sprite) {
            float u1 = 16, v1 = 16, u2 = 0, v2 = 0;
            for (Vertex vertex : vertices) {
                u1 = Math.min(u1, vertex.u());
                u2 = Math.max(u2, vertex.u());
                v1 = Math.min(v1, vertex.v());
                v2 = Math.max(v2, vertex.v());
            }
            NativeImage image = sprite.contents().getOriginalImage();
            int width = sprite.contents().width();
            int height = sprite.contents().height();
            boolean solid = false;
            for (int x = pixel(u1, width); x <= pixelEnd(u2, width); x++) {
                for (int y = pixel(v1, height); y <= pixelEnd(v2, height); y++) {
                    int alpha = image.getPixelRGBA(x, y) >>> 24;
                    if (alpha != 0 && alpha != 255) {
                        return 1;
                    }
                    solid |= alpha == 255;
                }
            }
            return solid ? 2 : 0;
        }

        private static int pixel(float at, int size) {
            return Math.max(0, Math.min(size - 1, (int) Math.floor(at / 16.0F * size + 0.001F)));
        }

        private static int pixelEnd(float at, int size) {
            return Math.max(0, Math.min(size - 1, (int) Math.ceil(at / 16.0F * size - 0.001F) - 1));
        }
    }
}
