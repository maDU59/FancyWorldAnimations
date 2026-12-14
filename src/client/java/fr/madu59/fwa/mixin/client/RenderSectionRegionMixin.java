package fr.madu59.fwa.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import fr.madu59.fwa.FancyWorldAnimationsClient;

@Mixin(SectionCompiler.class)
public abstract class RenderSectionRegionMixin {

    @WrapOperation(method = "compile", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;getBlockModel(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/block/model/BlockStateModel;"))
    private BlockStateModel fwa$hideAnimatedBlocks(BlockRenderDispatcher instance, BlockState state, Operation<net.minecraft.client.renderer.block.model.BlockStateModel> original, @Local(ordinal = 2) BlockPos pos) {
        return FancyWorldAnimationsClient.getStaticModel(original.call(instance, state), pos);
    }
}
