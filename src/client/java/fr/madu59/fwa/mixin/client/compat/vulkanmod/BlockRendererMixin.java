package fr.madu59.fwa.mixin.client.compat.vulkanmod;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.sugar.Local;

import fr.madu59.fwa.FancyWorldAnimationsClient;
import net.minecraft.core.BlockPos;
import net.vulkanmod.render.chunk.build.renderer.BlockRenderer;

@Mixin(BlockRenderer.class)
public class BlockRendererMixin {
    @WrapOperation(method = "renderBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/block/BlockRenderDispatcher;getBlockModel(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/client/renderer/block/model/BlockStateModel;"))
    public BlockStateModel fwa$renderBlock(BlockRenderDispatcher instance, BlockState state, Operation<BlockStateModel> original, @Local(argsOnly = true) BlockPos pos){
        return FancyWorldAnimationsClient.getStaticModel(original.call(instance, state), pos);
    }
}
