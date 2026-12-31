package fr.madu59.fwa.rendering.model;

import java.util.List;

import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

public class InvisibleModel implements BlockStateModel{
    private final BlockStateModel model;

    public InvisibleModel(BlockStateModel model) {
        this.model = model;
    }

    public static BlockStateModel getInvisibleModel(BlockStateModel originalModel, BlockState state){
        return (originalModel instanceof InvisibleModel ? originalModel : new InvisibleModel(originalModel));
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
        int start = parts.size();
        this.model.collectParts(random, parts);
        int end = parts.size();

        for(int i = start; i < end; i++) {
            BlockStateModelPart part = parts.get(i);
            if (!(part instanceof InvisibleModelPart)) {
                parts.set(i, new InvisibleModelPart(part));
            }
        }

    }

    @Override
    public Material.Baked particleMaterial() {
        return this.model.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return this.model.materialFlags();
    }
}
