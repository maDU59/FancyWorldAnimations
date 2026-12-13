package fr.madu59.fwa.rendering;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;

public class AnimationBlockData {
    private final BlockState state;
    private final BlockPos pos;
    private final int x;
    private final int y;
    private final int z;
    private final int light;
    private final boolean shaded;
    private ChunkRenderTypeSet renderTypes = null;

    public AnimationBlockData(BlockState state, BlockPos pos, int light){
        this(state, pos, light, true);
    }

    public AnimationBlockData(BlockState state, BlockPos pos, int light, boolean shaded){
        this.state = state;
        this.pos = pos;
        this.x = pos.getX();
        this.y = pos.getY();
        this.z = pos.getZ();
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
        return  x;
    }

    public int getPosY(){
        return  y;
    }

    public int getPosZ(){
        return  z;
    }

    public BlockState getBlockState(){
        return state;
    }

    public int getLight(){
        return light;
    }

    public void setRenderTypes(ChunkRenderTypeSet renderTypes){
        this.renderTypes = renderTypes;
    }

    public ChunkRenderTypeSet getRenderTypes(){
        return renderTypes;
    }

    public int getLightEmission(){
        return state.getLightEmission();
    }
}
