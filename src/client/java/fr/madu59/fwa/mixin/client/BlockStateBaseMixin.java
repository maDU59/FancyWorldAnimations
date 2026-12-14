package fr.madu59.fwa.mixin.client;

import fr.madu59.fwa.FancyWorldAnimationsClient;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateBaseMixin {
    @Inject(method = "getFaceOcclusionShape", at = @At("HEAD"), cancellable = true)
    public void fwa$preventCullingAgainstAnimatedBlocks(Direction direction, CallbackInfoReturnable<VoxelShape> cir) {
        if (FancyWorldAnimationsClient.typeOf(((BlockBehaviour.BlockStateBase)(Object) this).getBlock().defaultBlockState()) != FancyWorldAnimationsClient.Type.USELESS) {
            cir.setReturnValue(Shapes.empty());
        }
    }
}
