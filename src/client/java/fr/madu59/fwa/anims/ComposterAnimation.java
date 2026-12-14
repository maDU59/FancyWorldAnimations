package fr.madu59.fwa.anims;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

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

public class ComposterAnimation extends Animation{

    private BlockStateModel model;
    private List<BlockStateModelPart> parts;

    
    public ComposterAnimation(BlockPos position, double startTick, boolean oldIsOpen, boolean newIsOpen, BlockState oldState, BlockState newState) {
        super(position, startTick, oldIsOpen, newIsOpen, oldState, newState);
    }

    @Override
    public void updateModel(){
        List<BlockStateModelPart> newParts = new ArrayList<>();
        RandomSource random = RandomSource.create(newState.getSeed(position));
        model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(newState);
        model.collectParts(random, newParts);
        parts = newParts;
    }

    @Override
    protected BlockStateModel createStaticModel(BlockStateModel originalModel) {
        if (newState.getValue(BlockStateProperties.LEVEL_COMPOSTER) < oldState.getValue(BlockStateProperties.LEVEL_COMPOSTER)){
            return Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(newState);
        }
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(oldState);
    }

    @Override
    public double getAnimDuration() {
        return 10 / SettingsManager.COMPOSTER_SPEED.getValue();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Enum<T>> T getCurve() {
        return (T) SettingsManager.COMPOSTER_EASING.getValue();
    }

    @Override
    public boolean isEnabled(BlockState state){
        return SettingsManager.COMPOSTER_STATE.getValue();
    }

    private float getPosition(double nowTick, double newPos, double oldPos){
        return (float)((oldPos-newPos)-(oldPos-newPos) * Curves.ease(getProgress(nowTick), getCurve()));
    }

    private double getHeight(BlockState state){
        return Math.min((state.getValue(BlockStateProperties.LEVEL_COMPOSTER) * 2.0 + 1.0) / 16.0, 15.0/16.0);
    }

    @Override
    public void render(AnimationRenderingContext context) {
        PoseStack poseStack = context.getPoseStack();

        int light = getLight();

        for(BlockStateModelPart part: parts){
            float dy = getPosition(context.getNowTick(), getHeight(newState), getHeight(oldState));
            poseStack.translate(0,dy,0);

            for(Direction dir : AnimationRenderer.DIRECTIONS_WITH_NULL){
                renderFilteredQuads(poseStack, part.getQuads(dir), true, light);
            }
        }
    }

    private void renderFilteredQuads(PoseStack poseStack, List<BakedQuad> quads, boolean wantCompost, int light) {
        PoseStack.Pose pose = poseStack.last().copy();
        for (BakedQuad quad : quads) {
            String path = quad.materialInfo().sprite().contents().name().getPath();
            if ((path.endsWith("_compost") || path.contains("_ready")) == wantCompost) {
                AnimationRenderer.renderQuad(pose, quad, 1.0f, 1.0f, 1.0f, 1.0f, light, getAnimationBlockData());
            }
        }
    }
}
