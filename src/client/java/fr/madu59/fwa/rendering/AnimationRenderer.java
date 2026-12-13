package fr.madu59.fwa.rendering;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack;

import fr.madu59.fwa.compat.ModCompat;
import fr.madu59.fwa.utils.Backport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModelPart;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.*;

public class AnimationRenderer {

    private static float bottomShade = 0;
    private static float topShade = 0;
    private static float ZShade = 0;
    private static float XShade = 0;
    public static final Direction[] DIRECTIONS_WITH_NULL = {
        null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };
    private static final Map<RenderType, QuadBatch> buffers = new HashMap<>();
    private static MultiBufferSource bufferSource;
    private static AnimationRenderingContext context;

    private static final float INVISIBLE_SCALE_VALUE = 0.0002f;

    public static void prepareFrame(AnimationRenderingContext context){
        if(!context.isShadow()){
            ClientLevel level = Minecraft.getInstance().level;
            bottomShade = level.getShade(Direction.DOWN, true);
            topShade = level.getShade(Direction.UP, true);
            ZShade = level.getShade(Direction.NORTH, true);
            XShade = level.getShade(Direction.EAST, true);
        }
        AnimationRenderer.context = context;
        bufferSource = context.getBufferSource();
        for(QuadBatch batch: buffers.values()){
            batch.clear();
        }
    }

    public static void renderModel(PoseStack.Pose pose, List<BlockModelPart> parts, float a, float r, float g, float b, int light, AnimationBlockData blockData){
        for (int i = 0; i < parts.size(); i++){
            BlockModelPart part = parts.get(i);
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

        if(shouldBeCulled(pose, bakedQuad)) return;

        Vector3fc dir = bakedQuad.direction().getUnitVec3f();
        float shade = blockData.isShaded()? getShade(dir.x(), dir.y(), dir.z(), pose) : 1.0f;
        int color = ARGB.colorFromFloat(a,r*shade,g*shade,b*shade);

        RenderType renderType;
        if(a < 1.0f){
            renderType = RenderType.translucentMovingBlock();
        } else {
            renderType = switch (ItemBlockRenderTypes.getChunkRenderType(blockData.getBlockState())) {
                case ChunkSectionLayer.TRANSLUCENT -> RenderType.translucentMovingBlock();
                case ChunkSectionLayer.CUTOUT -> RenderType.cutoutMipped();
                case ChunkSectionLayer.SOLID -> RenderType.solid();
                default -> RenderType.cutoutMipped();
            };
        }

        buffers.computeIfAbsent(renderType, k -> new QuadBatch()).add(pose, bakedQuad, light, color, blockData);
    }

    public static void renderBuffers(){
        for(Map.Entry<RenderType, QuadBatch> entry : buffers.entrySet()){
            QuadBatch batch = entry.getValue();
            if(batch.size() == 0) continue;
            RenderType renderType = entry.getKey();
            VertexConsumer consumer = bufferSource.getBuffer(renderType);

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

                consumer.putBulkData(batch.pose(i), batch.bakedQuad(i), ARGB.redFloat(batch.color(i)), ARGB.greenFloat(batch.color(i)), ARGB.blueFloat(batch.color(i)), ARGB.alphaFloat(batch.color(i)), batch.light(i), OverlayTexture.NO_OVERLAY);
            }
            ModCompat.endBlock(consumer);
        }
    }

    public static BakedQuad[] flattenModel(List<BlockModelPart> parts){
        List<BakedQuad> quads = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++){
            BlockModelPart part = parts.get(i);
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

    public static void endBatch(MultiBufferSource bufferSource){
        if(bufferSource instanceof BufferSource bs){
            bs.endBatch();
        }
    }

    public static boolean shouldBeCulled(PoseStack.Pose pose, BakedQuad bakedQuad){
        Matrix4f mat = pose.pose();
        float t0x = mat.m30();
        float t0y = mat.m31();
        float t0z = mat.m32();

        float x0 = Backport.getPosX(bakedQuad, 0);
        float y0 = Backport.getPosY(bakedQuad, 0);
        float z0 = Backport.getPosZ(bakedQuad, 0);

        float e1x = Backport.getPosX(bakedQuad, 1) - x0, e1y = Backport.getPosY(bakedQuad, 1) - y0, e1z = Backport.getPosZ(bakedQuad, 1) - z0;
        float e2x = Backport.getPosX(bakedQuad, 2) - x0, e2y = Backport.getPosY(bakedQuad, 2) - y0, e2z = Backport.getPosZ(bakedQuad, 2) - z0;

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
        return (originalModel != null && originalModel instanceof InvisibleModel ? originalModel : new InvisibleModel(originalModel));
    }

    private static float scaleCoordinate(float value) {
        return 0.5F + (value - 0.5F) * INVISIBLE_SCALE_VALUE;
    }

    private static int[] scaleVertices(int[] vertices) {
        int[] scaledVertices = vertices.clone();
        for (int i = 0; i < vertices.length; i += 8) {
            float x = Float.intBitsToFloat(vertices[i]);
            float y = Float.intBitsToFloat(vertices[i + 1]);
            float z = Float.intBitsToFloat(vertices[i + 2]);

            scaledVertices[i] = Float.floatToIntBits(scaleCoordinate(x));
            scaledVertices[i + 1] = Float.floatToIntBits(scaleCoordinate(y));
            scaledVertices[i + 2] = Float.floatToIntBits(scaleCoordinate(z));
        }
        return scaledVertices;
    }

    private static BakedQuad scaleQuad(BakedQuad quad) {
        return new BakedQuad(scaleVertices(quad.vertices()), quad.tintIndex(), quad.direction(), quad.sprite(), quad.shade(), quad.lightEmission());
    }

    private static class InvisibleModel implements BlockStateModel{

        private final BlockStateModel model;

        public InvisibleModel(BlockStateModel model) {
            this.model = model;
        }

        @Override
        public void collectParts(RandomSource random, List<BlockModelPart> parts) {
            int start = parts.size();
            this.model.collectParts(random, parts);
            int end = parts.size();

            for(int i = start; i < end; i++) {
                BlockModelPart part = parts.get(i);
                if (!(part instanceof InvisibleBlockModelPart)) {
                    parts.set(i, new InvisibleBlockModelPart(part));
                }
            }

        }

        public TextureAtlasSprite particleIcon() {
            return this.model.particleIcon();
        }
    }

    private static final class InvisibleBlockModelPart implements BlockModelPart {
        private final BlockModelPart part;
        private final Map<Direction, List<BakedQuad>> directions = new HashMap<Direction, List<BakedQuad>>();

        private InvisibleBlockModelPart(BlockModelPart originalPart) {
            this.part = originalPart;
        }

        @Override
        public List<BakedQuad> getQuads(Direction direction) {
            return this.directions.computeIfAbsent(direction, (k) -> scaleQuads(this.part.getQuads(k)));
        }

        @Override
        public boolean useAmbientOcclusion() {
            return false;
        }

        public TextureAtlasSprite particleIcon() {
            return this.part.particleIcon();
        }

        private static List<BakedQuad> scaleQuads(List<BakedQuad> quads) {
            if (quads.isEmpty()) {
                return quads;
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
