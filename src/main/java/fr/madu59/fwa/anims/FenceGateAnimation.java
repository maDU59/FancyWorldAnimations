package fr.madu59.fwa.anims;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.RenderType;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector3fc;

import com.mojang.blaze3d.vertex.PoseStack;

import fr.madu59.fwa.config.SettingsManager;
import fr.madu59.fwa.utils.Backport;
import fr.madu59.fwa.rendering.AnimationRenderingContext;
import fr.madu59.fwa.rendering.AnimationRenderer;
import fr.madu59.fwa.utils.Curves;
import fr.madu59.fwa.utils.ModelSplitHelper;
import fr.madu59.fwa.utils.ModelSplitHelper.FenceGate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class FenceGateAnimation extends Animation{

    private RandomSource random;
    private BakedModel model;
    private ArrayList<FenceGate> fenceGates;
    private List<RenderType> renderTypes;
    private Direction facing;


    public FenceGateAnimation(BlockPos position, double startTick, boolean oldIsOpen, boolean newIsOpen, BlockState oldState, BlockState newState) {
        super(position, startTick, oldIsOpen, newIsOpen, oldState, newState);
    }

    @Override
    public void updateModel(){

        random = RandomSource.create();
        model = Minecraft.getInstance().getBlockRenderer().getBlockModel(defaultState);

        facing = defaultState.getValue(BlockStateProperties.HORIZONTAL_FACING);

        this.fenceGates = new ArrayList<>();
        ModelData modelData = getAnimationBlockData().getModelData(model);
        random.setSeed(defaultState.getSeed(position));
        renderTypes = model.getRenderTypes(defaultState, random, modelData).asList();

        for(RenderType renderType : renderTypes){
            List<BakedQuad> quads = new ArrayList<>();
            for(Direction dir : AnimationRenderer.DIRECTIONS_WITH_NULL){
                random.setSeed(defaultState.getSeed(position));
                quads.addAll(model.getQuads(defaultState, dir, random, modelData, renderType));
            }
            fenceGates.add(splitFenceGateQuads(quads, facing));
        }
    }

    @Override
    public double getAnimDuration() {
        return 10 / SettingsManager.FENCEGATE_SPEED.getValue();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Enum<T>> T getCurve() {
        return (T) SettingsManager.FENCEGATE_EASING.getValue();
    }

    @Override
    public boolean isEnabled(BlockState state){
        return SettingsManager.FENCEGATE_STATE.getValue();
    }

    private double getStartAngle(boolean isOpen){
        if (!isOpen) return 0f;
        return 90f;
    }

    private double getAngle(double nowTick, Direction facing) {
        double angle1 = getStartAngle(this.oldIsOpen);
        double angle2 = getStartAngle(this.newIsOpen);
        double progress = Curves.ease(getProgress(nowTick), getCurve());
        if (newIsOpen) progress = -1+progress;
        double finalAngle = angle1 + (angle2 - angle1) * progress;
        if(facing == Direction.NORTH || facing == Direction.WEST){
            finalAngle = -finalAngle;
        }
        return finalAngle;
    }
    
    @Override
    public void render(AnimationRenderingContext context) {
        PoseStack poseStack = context.getPoseStack();

        int light = getLight();

        for(int i = 0; i < renderTypes.size(); i++){
            getAnimationBlockData().setRenderType(renderTypes.get(i));
            renderQuads(poseStack, fenceGates.get(i).postQuadList(), light);
        }

        boolean onAxisZ = (facing.getAxis() == Axis.Z);
        float leftPivotX = onAxisZ ? (1.0f / 16.0f) : 0.5f;
        float leftPivotZ = onAxisZ ? 0.5f : (1.0f / 16.0f);
        float rightPivotX = onAxisZ ? (15.0f / 16.0f) : 0.5f;
        float rightPivotZ = onAxisZ ? 0.5f : (15.0f / 16.0f);

        float angle = (float)getAngle(context.getNowTick(), facing);
        float leftAngle = onAxisZ ? -angle : angle;
        float rightAngle = onAxisZ ? angle : -angle;

        poseStack.translate(leftPivotX, 0.0f, leftPivotZ);
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(leftAngle));
        poseStack.translate(-leftPivotX, 0.0f, -leftPivotZ);
        for(int i = 0; i < renderTypes.size(); i++){
            getAnimationBlockData().setRenderType(renderTypes.get(i));
            renderQuads(poseStack, fenceGates.get(i).leftQuadList(), light);
        }

        poseStack.translate(leftPivotX, 0.0f, leftPivotZ);
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-leftAngle));
        poseStack.translate(-leftPivotX, 0.0f, -leftPivotZ);

        poseStack.translate(rightPivotX, 0.0f, rightPivotZ);
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(rightAngle));
        poseStack.translate(-rightPivotX, 0.0f, -rightPivotZ);
        for(int i = 0; i < renderTypes.size(); i++){
            getAnimationBlockData().setRenderType(renderTypes.get(i));
            renderQuads(poseStack, fenceGates.get(i).rightQuadList(), light);
        }
    }

    private void renderQuads(PoseStack poseStack, List<BakedQuad> quads, int light) {
        PoseStack.Pose pose = Backport.copyPose(poseStack);
        for (BakedQuad quad : quads) {
            AnimationRenderer.renderQuad(pose, quad, 1.0f, 1.0f, 1.0f, 1.0f, light, getAnimationBlockData());
        }
    }

    public FenceGate splitFenceGateQuads(List<BakedQuad> quads, Direction facing){

        List<BakedQuad> post = new ArrayList<>();
        List<BakedQuad> left = new ArrayList<>();
        List<BakedQuad> right = new ArrayList<>();

        for (BakedQuad quad : quads) {
            
            Vector3fc pos1 = Backport.getPos(quad, 0);
            Vector3fc pos2 = Backport.getPos(quad, 1);
            Vector3fc pos3 = Backport.getPos(quad, 2);
            Vector3fc pos4 = Backport.getPos(quad, 3);

            float min, max, min2, max2;
            if(facing.getAxis() == Axis.X){
                min = Math.min(pos1.z(), Math.min(pos2.z(), Math.min(pos3.z(), pos4.z())));
                max = Math.max(pos1.z(), Math.max(pos2.z(), Math.max(pos3.z(), pos4.z())));
                min2 = Math.min(pos1.x(), Math.min(pos2.x(), Math.min(pos3.x(), pos4.x())));
                max2 = Math.max(pos1.x(), Math.max(pos2.x(), Math.max(pos3.x(), pos4.x())));
            }
            else{
                min = Math.min(pos1.x(), Math.min(pos2.x(), Math.min(pos3.x(), pos4.x())));
                max = Math.max(pos1.x(), Math.max(pos2.x(), Math.max(pos3.x(), pos4.x())));
                min2 = Math.min(pos1.z(), Math.min(pos2.z(), Math.min(pos3.z(), pos4.z())));
                max2 = Math.max(pos1.z(), Math.max(pos2.z(), Math.max(pos3.z(), pos4.z())));
            }

            if ((ModelSplitHelper.gte(max2, 0.5625f) || ModelSplitHelper.lte(min2, 0.4375f))  || (ModelSplitHelper.gte(min, 0.125f) && ModelSplitHelper.lte(max, 0.875f) && !(ModelSplitHelper.is(max,min) && (ModelSplitHelper.lte(max,0.125f) || ModelSplitHelper.gte(max, 0.875f))))) {
                if(ModelSplitHelper.is(min,0.5f) && ModelSplitHelper.is(max,0.5f)){
                    right.add(quad);
                    left.add(quad);
                }
                else if(ModelSplitHelper.gte(min,0.5f) && ModelSplitHelper.gte(max,0.5f)){
                    right.add(quad);
                }
                else{
                    left.add(quad);
                }
            }
            else{
                post.add(quad);
            }
        }

        return new FenceGate(post, left, right);
    }
}
