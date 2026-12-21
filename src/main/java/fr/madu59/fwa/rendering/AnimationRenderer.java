package fr.madu59.fwa.rendering;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.data.ModelData;
import java.util.Map;

import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack;

import fr.madu59.fwa.compat.ModCompat;
import fr.madu59.fwa.utils.Backport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.*;

public class AnimationRenderer {

    private static float bottomShade = 0;
    private static float topShade = 0;
    private static float ZShade = 0;
    private static float XShade = 0;
    private static boolean shouldShade = true;
    public static final Direction[] DIRECTIONS_WITH_NULL = {
        null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };
    private static final Map<RenderType, QuadBatch> buffers = new HashMap<>();
    private static MultiBufferSource bufferSource;
    private static AnimationRenderingContext context;
    private static ClientLevel level;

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
        level = Minecraft.getInstance().level;
        for(QuadBatch batch: buffers.values()){
            batch.clear();
        }
    }

    public static void renderModel(PoseStack.Pose pose, BakedModel model, float a, float r, float g, float b, int light, AnimationBlockData blockData, RandomSource random, BlockState blockState){
        long seed = blockState.getSeed(blockData.getPos());
        ModelData modelData = blockData.getModelData(model);
        ChunkRenderTypeSet renderTypes = model.getRenderTypes(blockData.getBlockState(), level.random, modelData);
        for (int j = 0; j < DIRECTIONS_WITH_NULL.length; j++){
            random.setSeed(seed);
            for(RenderType renderType: renderTypes){
                blockData.setRenderType(renderType);
                List<BakedQuad> quads = model.getQuads(blockState, DIRECTIONS_WITH_NULL[j], random, modelData, renderType);
                int n = quads.size();
                if (n == 0) continue;
                for (int k = 0; k < n; k++){
                    renderQuad(pose, quads.get(k), a, r, g, b, light, blockData);
                }
                blockData.setRenderType(null);
            }
        }
    }

    public static void renderQuads(PoseStack.Pose pose, BakedQuad[] quads, float a, float r, float g, float b, int light, AnimationBlockData blockData){
        blockData.setRenderTypes(Minecraft.getInstance().getBlockRenderer().getBlockModel(blockData.getBlockState()).getRenderTypes(blockData.getBlockState(), level.random, ModelData.EMPTY));
        for (int i = 0; i < quads.length; i++){
            renderQuad(pose, quads[i], a, r, g, b, light, blockData);
        }
        blockData.setRenderTypes(null);
    }

    public static void renderQuad(PoseStack.Pose pose, BakedQuad bakedQuad, float a, float r, float g, float b, int light, AnimationBlockData blockData){
        if(a <= 0.0f){
            return;
        }

        if(shouldBeCulled(pose, bakedQuad)) return;

        if(bakedQuad.isTinted()){
            int color = Minecraft.getInstance().getBlockColors().getColor(blockData.getBlockState(), Minecraft.getInstance().level, blockData.getPos(), bakedQuad.getTintIndex());
            if(color != -1){
                r = r * (float) (color >> 16 & 255) / 255.0F;
                g = g * (float) (color >> 8 & 255) / 255.0F;
                b = b * (float) (color & 255) / 255.0F;
            }
        }

        Vector3f dir = bakedQuad.getDirection().step();
        float shade = blockData.isShaded()? getShade(dir.x(), dir.y(), dir.z(), pose) : 1.0f;
        int color = FastColor.ARGB32.color(Mth.floor(a * 255.0F),Mth.floor(r*shade * 255.0F),Mth.floor(g*shade * 255.0F),Mth.floor(b*shade * 255.0F));

        RenderType renderType;
        if(a < 1.0f){
            renderType = RenderType.translucentMovingBlock();
        } else {
            ChunkRenderTypeSet renderTypes = blockData.getRenderTypes();
            if(renderTypes == null){
                renderTypes = Minecraft.getInstance().getBlockRenderer().getBlockModel(blockData.getBlockState()).getRenderTypes(blockData.getBlockState(), level.random, blockData.getModelData(null));
            }

            if(renderTypes.contains(RenderType.translucent())){
                renderType = RenderType.translucentMovingBlock();
            }
            else if(renderTypes.contains(RenderType.cutoutMipped()) || renderTypes.contains(RenderType.cutout())){
                renderType = RenderType.cutoutMipped();
            } else {
                renderType = RenderType.solid();
            }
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

                consumer.putBulkData(batch.pose(i), batch.bakedQuad(i), FastColor.ARGB32.red(batch.color(i)) / 255.0f, FastColor.ARGB32.green(batch.color(i)) / 255.0f, FastColor.ARGB32.blue(batch.color(i)) / 255.0f, batch.light(i), OverlayTexture.NO_OVERLAY);
            }
            ModCompat.endBlock(consumer);
        }
    }

    public static BakedQuad[] flattenModel(BakedModel model, BlockState state, RandomSource random, BlockPos position){
        List<BakedQuad> quads = new ArrayList<>();
        for(int j = 0; j < DIRECTIONS_WITH_NULL.length; j++){
            random.setSeed(state.getSeed(position));
            quads.addAll(model.getQuads(state, DIRECTIONS_WITH_NULL[j], random));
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

    public static BakedModel getInvisibleModel(BakedModel originalModel, BlockState state){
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
        return new BakedQuad(scaleVertices(quad.getVertices()), quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
    }

    private static List<BakedQuad> scaleQuads(List<BakedQuad> quads) {
        if (quads.isEmpty()) {
            return quads;
        } else {
            List<BakedQuad> scaled = new ArrayList<BakedQuad>(quads.size());

            for(BakedQuad quad : quads) {
                scaled.add(scaleQuad(quad));
            }

            return List.copyOf(scaled);
        }
    }

    private static final class InvisibleModel implements BakedModel{
        private final BakedModel model;

        private InvisibleModel(BakedModel originalModel) {
            this.model = originalModel;
        }

        public TextureAtlasSprite getParticleIcon() {
            return this.model.getParticleIcon();
        }

        public List<BakedQuad> getQuads(BlockState state, Direction direction, RandomSource randomSource) {
            return scaleQuads(this.model.getQuads(state, direction, randomSource));
        }

        public ItemTransforms getTransforms() {
            return this.model.getTransforms();
        }

        public boolean isGui3d() {
            return false;
        }

        public boolean useAmbientOcclusion() {
            return false;
        }

        public boolean usesBlockLight() {
            return false;
        }

        public boolean isCustomRenderer() {
            return this.model.isCustomRenderer();
        }

        @Override
        public ItemOverrides getOverrides() {
            return this.model.getOverrides();
        }
    }
}
