package fr.madu59.fwa.anims;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import fr.madu59.fwa.compat.ModCompat;
import fr.madu59.fwa.compat.endremastered.EndRemasteredCompat;
import fr.madu59.fwa.config.SettingsManager;
import fr.madu59.fwa.rendering.AnimationRenderingContext;
import fr.madu59.fwa.rendering.AnimationRenderer;
import fr.madu59.fwa.utils.Curves;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class EndPortalFrameAnimation extends Animation{

    private List<BlockStateModelPart> parts;
    private BlockStateModel model;
    private List<BlockStateModelPart> eyeParts;
    private BlockStateModel eyeModel;
    
    public EndPortalFrameAnimation(BlockPos position, double startTick, boolean oldIsOpen, boolean newIsOpen, BlockState oldState, BlockState newState) {
        super(position, startTick, oldIsOpen, newIsOpen, oldState, newState);
    }

    @Override
    public void updateModel(){
        List<BlockStateModelPart> newParts = new ArrayList<>();
        RandomSource random = RandomSource.create(defaultState.getSeed(position));
        model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(defaultState);
        model.collectParts(Minecraft.getInstance().level, position, defaultState, random, newParts);
        parts = newParts;

        List<BlockStateModelPart> newEyeParts = new ArrayList<>();
        BlockState eyeState = defaultState.setValue(BlockStateProperties.EYE, true);
        RandomSource eyeRandom = RandomSource.create(eyeState.getSeed(position));
        eyeModel = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(eyeState);
        eyeModel.collectParts(Minecraft.getInstance().level, position, eyeState, eyeRandom, newEyeParts);
        eyeParts = newEyeParts;
    }

    @Override
    public double getAnimDuration() {
        return 10 / SettingsManager.END_PORTAL_FRAME_SPEED.getValue();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Enum<T>> T getCurve() {
        return (T) SettingsManager.END_PORTAL_FRAME_EASING.getValue();
    }

    @Override
    public boolean isEnabled(BlockState states){
        return SettingsManager.END_PORTAL_FRAME_STATE.getValue();
    }

    @Override
    public boolean hideOriginalBlock(){
        return newIsOpen;
    }

    @Override
    public BlockState getDefaultState(BlockState state){
        return state.setValue(BlockStateProperties.EYE, false);
    }

    public boolean hasInfiniteAnimation(){
        return SettingsManager.END_PORTAL_FRAME_INFINITE.getValue();
    }

    @Override
    public double getLifeSpan(){
        return !(hasInfiniteAnimation()  && !newIsOpen)? getAnimDuration() : Double.MAX_VALUE;
    }

    @Override
    public void render(AnimationRenderingContext context) {
        PoseStack poseStack = context.getPoseStack();
        int light = getLight();
        BlockStateModelPart part = eyeParts.get(0);

        if(newIsOpen){

            AnimationRenderer.renderModel(poseStack.last().copy(), parts, 1f, 1f, 1f, 1f, light, getAnimationBlockData());
            poseStack.translate(0f,2f/8f - (float)Curves.ease(getProgress(context.getNowTick()), getCurve())/4f,0f);

            if(ModCompat.isEndRemasteredLoaded() && EndRemasteredCompat.isEndRemasteredPortal(defaultState)){
                if(EndRemasteredCompat.renderEndPortalFrameAnimation(context, poseStack, position, light)) return;
            }
            renderFilteredQuads(poseStack, part.getQuads(null), true, light, 1f, 1f, 1f, 1f);
            for(Direction dir : Direction.values()){
                renderFilteredQuads(poseStack, part.getQuads(dir), true, light, 1f, 1f, 1f, 1f);
            }

        }
        else{
            float time = (float)(context.getNowTick() - this.startTick);
            float alpha = 0.1f + Math.abs((float)Math.sin(time * 0.07)) * 0.3f;

            renderFilteredQuads(poseStack, part.getQuads(null), true, light, 0f, 1f, 0f, alpha);
            for(Direction dir : Direction.values()){
                renderFilteredQuads(poseStack, part.getQuads(dir), true, light, 0f, 1f, 0f, alpha);
            }

        }
    }

    private void renderFilteredQuads(PoseStack poseStack, List<BakedQuad> quads, boolean wantEye, int light, float r, float g, float b, float a) {
        PoseStack.Pose pose = poseStack.last().copy();
        for (BakedQuad quad : quads) {
            String path = quad.materialInfo().sprite().contents().name().getPath();
            if (path.contains("eye") == wantEye) {
                AnimationRenderer.renderQuad(pose, quad, a, r, g, b, light, getAnimationBlockData());
            }
        }
    }
}
