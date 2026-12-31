package fr.madu59.fwa.rendering;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReferenceArray;

import com.mojang.blaze3d.vertex.PoseStack.Pose;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.madu59.fwa.compat.ModCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.*;

public class AnimationRenderer {

    private static SubmitNodeCollector collector;
    private static float bottomShade = 0;
    private static float topShade = 0;
    private static float ZShade = 0;
    private static float XShade = 0;
    public static final Direction[] DIRECTIONS_WITH_NULL = {
        null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };
    private static final Map<RenderType, QuadBatch> buffers = new HashMap<>();
    private static AnimationRenderingContext context;

    private static final Matrix4fc SHRINK_MATRIX = new Matrix4f()
    .translation(0.5f, 0.5f, 0.5f)
    .scale(0.0002f)
    .translate(-0.5f, -0.5f, -0.5f);

    public static void prepareFrame(AnimationRenderingContext context){
        if(!context.isShadow()){
            CardinalLighting cardinalLighting = Minecraft.getInstance().level.cardinalLighting();
            bottomShade = cardinalLighting.byFace(Direction.DOWN);
            topShade = cardinalLighting.byFace(Direction.UP);
            ZShade = cardinalLighting.byFace(Direction.NORTH);
            XShade = cardinalLighting.byFace(Direction.EAST);
        }
        AnimationRenderer.context = context;
        collector = context.getSubmitNodeCollector();
        for(QuadBatch batch: buffers.values()){
            batch.clear();
        }
    }

    public static void renderModel(PoseStack.Pose pose, List<BlockStateModelPart> parts, float a, float r, float g, float b, int light, AnimationBlockData blockData){
        for (int i = 0; i < parts.size(); i++){
            BlockStateModelPart part = parts.get(i);
            for (int j = 0; j < DIRECTIONS_WITH_NULL.length; j++){
                List<BakedQuad> quads = part.getQuads(DIRECTIONS_WITH_NULL[j]);
                int n = quads.size();
                if (n == 0) continue;
                for (int k = 0; k < n; k++){
                    renderQuad(pose, quads.get(k), a, r, g, b, light, blockData);
                }
            }
        }
    }

    public static void renderQuads(PoseStack.Pose pose, BakedQuad[] quads, float a, float r, float g, float b, int light, AnimationBlockData blockData){
        for (int i = 0; i < quads.length; i++){
            renderQuad(pose, quads[i], a, r, g, b, light, blockData);
        }
    }

    public static void renderQuad(PoseStack.Pose pose, BakedQuad bakedQuad, float a, float r, float g, float b, int light, AnimationBlockData blockData){
        if(a <= 0.0f){
            return;
        }

        if(!context.isShadow() && shouldBeCulled(pose, bakedQuad)) return;

        if(bakedQuad.materialInfo().isTinted()){
            List<BlockTintSource> tintSources = Minecraft.getInstance().getBlockColors().getTintSources(blockData.getBlockState());
            int index = bakedQuad.materialInfo().tintIndex();
            if (index >= 0 && index < tintSources.size()) {
                int color = tintSources.get(index).colorInWorld(blockData.getBlockState(), Minecraft.getInstance().level, blockData.getPos());
                if (color != -1) {
                    r = r * (float) (color >> 16 & 255) / 255.0F;
                    g = g * (float) (color >> 8 & 255) / 255.0F;
                    b = b * (float) (color & 255) / 255.0F;
                }
            }
        }

        Vector3fc dir = bakedQuad.direction().getUnitVec3f();
        float shade = blockData.isShaded()? getShade(dir.x(), dir.y(), dir.z(), pose) : 1.0f;
        int color = ARGB.colorFromFloat(a,r*shade,g*shade,b*shade);

        RenderType renderType;
        if(a < 1.0f){
            renderType = RenderTypes.translucentMovingBlock();
        } else {
            renderType = switch (bakedQuad.materialInfo().layer()) {
                case ChunkSectionLayer.TRANSLUCENT -> RenderTypes.translucentMovingBlock();
                case ChunkSectionLayer.CUTOUT -> RenderTypes.cutoutMovingBlock();
                case ChunkSectionLayer.SOLID -> RenderTypes.solidMovingBlock();
                default -> RenderTypes.cutoutMovingBlock();
            };
        }

        buffers.computeIfAbsent(renderType, k -> new QuadBatch()).add(pose, bakedQuad, light, color, blockData);
    }

    public static void renderBuffers(){
        PoseStack poseStack = new PoseStack();
        QuadInstance quadInstance = new QuadInstance();
        for(Map.Entry<RenderType, QuadBatch> entry : buffers.entrySet()){
            QuadBatch batch = entry.getValue();
            if(batch.size() == 0) continue;
            RenderType renderType = entry.getKey();
            collector.submitCustomGeometry(
                poseStack,
                renderType,
                (Pose currentPose, VertexConsumer consumer) -> {
                    AnimationBlockData lastBlockData = null;

                    for(int i = 0; i < batch.size(); i++){
                        AnimationBlockData blockData = batch.blockData(i);
                        if(blockData != lastBlockData){
                            if(lastBlockData != null){
                                ModCompat.endBlock(consumer);
                            }
                            lastBlockData = blockData;
                            ModCompat.beginBlock(consumer, lastBlockData);
                        }

                        quadInstance.setLightCoords(batch.light(i));
                        quadInstance.setColor(batch.color(i));
                        consumer.putBakedQuad(
                            batch.pose(i), batch.bakedQuad(i), quadInstance
                        );
                    }
                    ModCompat.endBlock(consumer);
                }
            );
        }
    }

    public static BakedQuad[] flattenModel(List<BlockStateModelPart> parts){
        List<BakedQuad> quads = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++){
            BlockStateModelPart part = parts.get(i);
            for (int j = 0; j < DIRECTIONS_WITH_NULL.length; j++){
                quads.addAll(part.getQuads(DIRECTIONS_WITH_NULL[j]));
            }
        }
        return quads.toArray(new BakedQuad[0]);
    }

    public static float getShade(float nx, float ny, float nz, PoseStack.Pose pose){
        if (AnimationRenderer.context.isShadow()) return 1f;
        Matrix3fc m = pose.normal();
        float x = m.m00() * nx + m.m10() * ny + m.m20() * nz;
        float y = m.m01() * nx + m.m11() * ny + m.m21() * nz;
        float z = m.m02() * nx + m.m12() * ny + m.m22() * nz;
        float x2 = x * x, y2 = y * y, z2 = z * z;
        float yShade = y > 0f ? topShade : bottomShade;
        return (x2 * XShade + y2 * yShade + z2 * ZShade) / (x2 + y2 + z2);
    }

    public static boolean shouldBeCulled(Pose pose, BakedQuad bakedQuad){
        Matrix4f mat = pose.pose();
        float t0x = mat.m30();
        float t0y = mat.m31();
        float t0z = mat.m32();

        Vector3fc p0 = bakedQuad.position0();
        Vector3fc p1 = bakedQuad.position1();
        Vector3fc p2 = bakedQuad.position2();

        float x0 = p0.x();
        float y0 = p0.y();
        float z0 = p0.z();

        float e1x = p1.x() - x0, e1y = p1.y() - y0, e1z = p1.z() - z0;
        float e2x = p2.x() - x0, e2y = p2.y() - y0, e2z = p2.z() - z0;

        float dirX = e1y * e2z - e1z * e2y;
        float dirY = e1z * e2x - e1x * e2z;
        float dirZ = e1x * e2y - e1y * e2x;

        float ux = mat.m00() * t0x + mat.m01() * t0y + mat.m02() * t0z;
        float uy = mat.m10() * t0x + mat.m11() * t0y + mat.m12() * t0z;
        float uz = mat.m20() * t0x + mat.m21() * t0y + mat.m22() * t0z;
        float s2 = mat.m00() * mat.m00() + mat.m01() * mat.m01() + mat.m02() * mat.m02();

        float d = s2 * (dirX * x0 + dirY * y0 + dirZ * z0) + (dirX * ux + dirY * uy + dirZ * uz);
        return d > 0f;
    }

    public static BlockStateModel getInvisibleModel(BlockStateModel originalModel, BlockState state){
        if (originalModel == null || originalModel instanceof InvisibleModel) {
            return originalModel;
        }
        return new InvisibleModel(originalModel);
    }

    private static Vector3fc scaleVertex(Vector3fc position) {
        return SHRINK_MATRIX.transformPosition(new Vector3f(position));
    }

    private static BakedQuad scaleQuad(BakedQuad quad) {
        return new BakedQuad(scaleVertex(quad.position0()), scaleVertex(quad.position1()), scaleVertex(quad.position2()), scaleVertex(quad.position3()), quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(), quad.materialInfo());
    }

    private static class InvisibleModel implements BlockStateModel{

        private final BlockStateModel model;

        public InvisibleModel(BlockStateModel model) {
            this.model = model;
        }

        @Override
        public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
            int start = parts.size();
            this.model.collectParts(random, parts);
            int end = parts.size();

            for(int i = start; i < end; i++) {
                BlockStateModelPart part = parts.get(i);
                if (part != null && !(part instanceof InvisibleBlockStateModelPart)) {
                    parts.set(i, new InvisibleBlockStateModelPart(part));
                }
            }

        }

        @Override
        public Material.Baked particleMaterial() {
            return this.model.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return this.model.materialFlags();
        }
    }

    private static final class InvisibleBlockStateModelPart implements BlockStateModelPart {
        private static final int DIRECTION_COUNT = Direction.values().length;
        private final BlockStateModelPart part;
        private final AtomicReferenceArray<List<BakedQuad>> directions = new AtomicReferenceArray<>(DIRECTION_COUNT + 1);

        private InvisibleBlockStateModelPart(BlockStateModelPart originalPart) {
            this.part = originalPart;
        }

        @Override
        public List<BakedQuad> getQuads(Direction direction) {
            int index = direction == null ? DIRECTION_COUNT : direction.ordinal();
            List<BakedQuad> cached = this.directions.get(index);
            if (cached != null) {
                return cached;
            }
            List<BakedQuad> scaled = scaleQuads(this.part.getQuads(direction));
            return this.directions.compareAndSet(index, null, scaled) ? scaled : this.directions.get(index);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return false;
        }

        @Override
        public Material.Baked particleMaterial() {
            return this.part.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return this.part.materialFlags();
        }

        private static List<BakedQuad> scaleQuads(List<BakedQuad> quads) {
            if (quads == null || quads.isEmpty()) {
                return quads == null ? List.of() : quads;
            } else {
                List<BakedQuad> scaledQuads = new ArrayList<BakedQuad>(quads.size());

                for(BakedQuad quad : quads) {
                    scaledQuads.add(scaleQuad(quad));
                }

                return scaledQuads;
            }
        }
    }
}
