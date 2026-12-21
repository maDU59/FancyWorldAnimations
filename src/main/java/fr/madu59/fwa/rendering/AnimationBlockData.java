package fr.madu59.fwa.rendering;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;

public class AnimationBlockData {
    private final BlockState state;
    private final BlockPos pos;
    private final int x;
    private final int y;
    private final int z;
    private final int light;
    private final boolean shaded;
    private ChunkRenderTypeSet renderTypes = null;
    private final ModelData beModelData;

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
        if(Minecraft.getInstance().level != null) {
            BlockEntity be = Minecraft.getInstance().level.getBlockEntity(pos);
            this.beModelData = be != null ? be.getModelData() : ModelData.EMPTY;
        }
        else{
            this.beModelData = ModelData.EMPTY;
        }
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

    public void setRenderType(RenderType renderType){
        if(renderType == null) this.renderTypes = ChunkRenderTypeSet.none();
        else this.renderTypes = ChunkRenderTypeSet.of(renderType);
    }

    public ChunkRenderTypeSet getRenderTypes(){
        return renderTypes;
    }

    public ModelData getModelData(BakedModel model){
        if(model == null) return beModelData;
        else return model.getModelData(Minecraft.getInstance().level, pos, state, beModelData);
    }

    public int getLightEmission(){
        return state.getLightEmission(Minecraft.getInstance().level, pos);
    }
}
