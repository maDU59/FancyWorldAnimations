package fr.madu59.fwa.mixin.compat.sodium;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import fr.madu59.fwa.FancyWorldAnimationsClient;
import fr.madu59.fwa.rendering.AnimationRenderer;

@Pseudo
@Mixin(
        targets = {"net/caffeinemc/sodium/client/render/chunk/compile/pipeline/BlockRenderer", "net/caffeinemc/mods/sodium/client/render/chunk/compile/pipeline/BlockRenderer", "me/jellysquid/mods/sodium/client/render/chunk/compile/pipeline/BlockRenderer"},
        remap = false,
        priority = 1001
)
public class BlockRendererMixin {

    @ModifyVariable(
            method = {"renderModel"},
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private BakedModel fwa$render(BakedModel originalModel, BakedModel model, BlockState state, BlockPos pos, BlockPos origin) {
        return FancyWorldAnimationsClient.shouldCancelBlockRendering(pos) ? AnimationRenderer.getInvisibleModel(originalModel, state) : originalModel;
    }

}

