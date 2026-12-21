package fr.madu59.fwa.rendering;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class AnimationBlockData {
    private final BlockState state;
    private final BlockPos pos;
    private final int light;
    private final boolean shaded;
    
    public AnimationBlockData(BlockState state, BlockPos pos, int light){
        this(state, pos, light, true);
    }

    public AnimationBlockData(BlockState state, BlockPos pos, int light, boolean shaded){
        this.state = state;
        this.pos = pos;
        this.light = light;
        this.shaded = shaded;
    }

    public boolean isShaded(){
        return shaded;
    }

    public BlockPos getPos(){
        return pos;
    }

    public int getPosX(){
        return pos.getX();
    }

    public int getPosY(){
        return pos.getY();
    }

    public int getPosZ(){
        return pos.getZ();
    }

    public BlockState getBlockState(){
        return state;
    }

    public int getLight(){
        return light;
    }

    public int getLightEmission(){
        return state.getLightEmission();
    }
}
