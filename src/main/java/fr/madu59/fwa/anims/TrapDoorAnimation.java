package fr.madu59.fwa.anims;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.madu59.fwa.compat.ModCompat;
import fr.madu59.fwa.config.SettingsManager;
import fr.madu59.fwa.rendering.AnimationRenderingContext;
import fr.madu59.fwa.rendering.AnimationRenderer;
import fr.madu59.fwa.utils.Curves;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

public class TrapDoorAnimation extends Animation{

    private BlockStateModel model;
    private List<BlockStateModelPart> parts;
    private final float pivotX;
    private final float pivotY;
    private final float pivotZ;
    private final Direction hingeSide;
    private final Half half;
    private final float dY;
    
    public TrapDoorAnimation(BlockPos position, double startTick, boolean oldIsOpen, boolean newIsOpen, BlockState oldState, BlockState newState) {
        super(position, startTick, oldIsOpen, newIsOpen, oldState, newState);

        ModCompat.disableCulling(defaultState);

        BlockState closedState = defaultState.setValue(BlockStateProperties.OPEN, false);
        Direction facing = defaultState.getValue(BlockStateProperties.HORIZONTAL_FACING);
        half = defaultState.getValue(BlockStateProperties.HALF);
        hingeSide = facing.getOpposite();

        VoxelShape collShape = closedState.getCollisionShape(Minecraft.getInstance().level, BlockPos.ZERO);
        AABB boundingBox = collShape.isEmpty() ? closedState.getShape(Minecraft.getInstance().level, BlockPos.ZERO).bounds() : collShape.bounds();

        float pivotX = (float) ((boundingBox.minX + boundingBox.maxX) * 0.5);
        float pivotZ = (float) ((boundingBox.minZ + boundingBox.maxZ) * 0.5);

        switch (hingeSide) {
            case EAST -> pivotX = (float) boundingBox.maxX;
            case WEST -> pivotX = (float) boundingBox.minX;
            case SOUTH -> pivotZ = (float) boundingBox.maxZ;
            case NORTH -> pivotZ = (float) boundingBox.minZ;
            default -> {}
        }
        this.pivotX = pivotX;
        this.pivotZ = pivotZ;
        pivotY = (half == Half.TOP) ? (float) boundingBox.maxY : (float) boundingBox.minY;

        float thickness = (float) (boundingBox.maxY - boundingBox.minY);
        float halfThickness = thickness > 0.0f ? thickness * 0.5f : (3.0f / 32.0f);
        dY = (half == Half.TOP) ? -halfThickness : halfThickness;
    }

    @Override
    public void updateModel(){
        List<BlockStateModelPart> newParts = new ArrayList<>();
        RandomSource random = RandomSource.create(defaultState.getSeed(position));
        model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(defaultState);
        model.collectParts(Minecraft.getInstance().level, position, defaultState, random, newParts);
        parts = newParts;
    }

    @Override
    public double getAnimDuration() {
        return 10 / SettingsManager.TRAPDOOR_SPEED.getValue();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends Enum<T>> T getCurve() {
        return (T) SettingsManager.TRAPDOOR_EASING.getValue();
    }

    @Override
    public boolean isEnabled(BlockState state){
        return SettingsManager.TRAPDOOR_STATE.getValue();
    }

    private double getStartAngle(boolean isOpen, Direction hingeSide){
        if (!isOpen) return 0.0f;
        return (hingeSide == Direction.NORTH || hingeSide == Direction.EAST) ? 90.0f : -90.0f;
    }

    private double getAngle(double nowTick, Direction hingeSide) {
        double angle1 = getStartAngle(this.oldIsOpen, hingeSide);
        double angle2 = getStartAngle(this.newIsOpen, hingeSide);
        double progress = Curves.ease(getProgress(nowTick), getCurve());
        if (newIsOpen) progress = -1+progress;
        return angle1 + (angle2 - angle1) * progress;
    }

    @Override
    public void render(AnimationRenderingContext context) {
        PoseStack poseStack = context.getPoseStack();

        double angle = getAngle(context.getNowTick(), hingeSide);
        if (half == Half.BOTTOM) angle = -angle;

        double rad = Math.toRadians(angle);
        float cos = (float) Math.cos(rad);
        float sin = (float) Math.sin(rad);

        float shiftX = 0.0f;
        float shiftY = 0.0f;
        float shiftZ = 0.0f;
        if (hingeSide == Direction.NORTH || hingeSide == Direction.SOUTH) {
            float rotY = dY * cos;
            float rotZ = dY * sin;
            shiftY = dY - rotY;
            shiftZ = -rotZ;
        } else {
            float rotX = -dY * sin;
            float rotY = dY * cos;
            shiftX = -rotX;
            shiftY = dY - rotY;
        }

        if(newIsOpen){
            shiftX = -shiftX;
            shiftZ = -shiftZ;
        }

        poseStack.translate(shiftX, shiftY, shiftZ);
        poseStack.translate(pivotX, pivotY, pivotZ);
        if (hingeSide == Direction.NORTH || hingeSide == Direction.SOUTH) {
            poseStack.mulPose(Axis.XP.rotationDegrees((float)angle));
        } else {
            poseStack.mulPose(Axis.ZP.rotationDegrees((float)angle));
        }
        poseStack.translate(-pivotX, -pivotY, -pivotZ);
        poseStack.translate(-shiftX, -shiftY, -shiftZ);

        int light = getLight();
        AnimationRenderer.renderModel(poseStack.last().copy(), parts, 1.0f, 1.0f, 1.0f, 1.0f, light, getAnimationBlockData());
    }
}
