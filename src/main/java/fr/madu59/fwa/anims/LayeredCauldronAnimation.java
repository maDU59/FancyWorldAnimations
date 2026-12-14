package fr.madu59.fwa.anims;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import fr.madu59.fwa.compat.ModCompat;
import fr.madu59.fwa.config.SettingsManager;
import fr.madu59.fwa.mixin.GetContentHeightInvoker;
import fr.madu59.fwa.rendering.AnimationRenderingContext;
import fr.madu59.fwa.rendering.AnimationRenderer;
import fr.madu59.fwa.utils.Curves;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.CauldronBlock;
import net.minecraft.world.level.block.LavaCauldronBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;

public class LayeredCauldronAnimation extends Animation{

    private BlockState oldBlockState;
    private BlockState newBlockState;
    private boolean isInverted;
    private BlockStateModel model;
    private List<BlockStateModelPart> parts;
    
    public LayeredCauldronAnimation(BlockPos position, double startTick, boolean oldIsOpen, boolean newIsOpen, BlockState oldState, BlockState newState) {
        super(position, startTick, oldIsOpen, newIsOpen, oldState, newState);
    }

    @Override
    public void updateModel(){
        if (newState.getBlock() instanceof CauldronBlock){
            newBlockState = oldState;
            oldBlockState = newState;
            isInverted = true;
        }
        else{
            newBlockState = newState;
            oldBlockState = oldState;
            isInverted = false;
        }

        List<BlockStateModelPart> newParts = new ArrayList<>();
        RandomSource random = RandomSource.create(newBlockState.getSeed(position));
        model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(newBlockState);
        model.collectParts(Minecraft.getInstance().level, position, newBlockState, random, newParts);
        parts = newParts;
    }

    @Override
    public double getAnimDuration() {
        return 10 / SettingsManager.CAULDRON_SPEED.getValue();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Enum<T>> T getCurve() {
        return (T) SettingsManager.CAULDRON_EASING.getValue();
    }

    @Override
    public boolean isEnabled(BlockState state){
        return SettingsManager.CAULDRON_STATE.getValue() && !ModCompat.isAmendmentsLoaded();
    }

    private float getPosition(double nowTick, double newPos, double oldPos){
        if (isInverted) return (float)((oldPos-newPos) * Curves.ease(getProgress(nowTick), getCurve()));
        else return (float)((oldPos-newPos)-(oldPos-newPos) * Curves.ease(getProgress(nowTick), getCurve()));
    }

    private double getHeight(BlockState state){
        if (state == null) return 4.0/16.0;
        if (state.getBlock() instanceof LayeredCauldronBlock) return ((GetContentHeightInvoker) state.getBlock()).fwa$getContentHeight(state);
        if (state.getBlock() instanceof LavaCauldronBlock) return 15.0/16.0;
        return 4.0/16.0;
    }

    @Override
    public void render(AnimationRenderingContext context) {
        PoseStack poseStack = context.getPoseStack();

        int light = getLight();
        BlockStateModelPart part = parts.get(0);

        renderFilteredQuads(poseStack, part.getQuads(null), false, light);
        for(Direction dir : Direction.values()){
            renderFilteredQuads(poseStack, part.getQuads(dir), false, light);
        }

        float dy = getPosition(context.getNowTick(), getHeight(newBlockState), getHeight(oldBlockState));
        poseStack.translate(0,dy,0);

        renderFilteredQuads(poseStack, part.getQuads(null), true, light);
        for(Direction dir : Direction.values()){
            renderFilteredQuads(poseStack, part.getQuads(dir), true, light);
        }
    }

    private void renderFilteredQuads(PoseStack poseStack, List<BakedQuad> quads, boolean wantLiquid, int light) {
        PoseStack.Pose pose = poseStack.last().copy();
        for (BakedQuad quad : quads) {
            String path = quad.materialInfo().sprite().contents().name().getPath();
            String last = path.split("/")[path.split("/").length-1];
            if ((path.contains("cauldron") && !last.contains("liquid") && !last.contains("water")) != wantLiquid){
                float r = 1.0f, g = 1.0f, b = 1.0f;

                if (quad.materialInfo().isTinted()) {
                    List<BlockTintSource> tintSources = Minecraft.getInstance().getBlockColors().getTintSources(newBlockState);
                    int index = quad.materialInfo().tintIndex();
                    if (index >= 0 && index < tintSources.size()) {
                        int color = tintSources.get(index).colorInWorld(newBlockState, Minecraft.getInstance().level, position);
                        if (color != -1){
                            r = (float) (color >> 16 & 255) / 255.0F;
                            g = (float) (color >> 8 & 255) / 255.0F;
                            b = (float) (color & 255) / 255.0F;
                        }
                    }
                }

                AnimationRenderer.renderQuad(pose, quad, 1.0f, r, g, b, light, getAnimationBlockData());
            }
        }
    }
}
