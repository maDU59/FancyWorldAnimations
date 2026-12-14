package fr.madu59.fwa.mixin.client;

import fr.madu59.fwa.FancyWorldAnimationsClient;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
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
    public void fwa$preventCullingAgainstAnimatedBlocks(BlockGetter level, BlockPos pos, Direction dir, CallbackInfoReturnable<VoxelShape> cir) {
        if (FancyWorldAnimationsClient.animations.containsAt(pos)) {
            cir.setReturnValue(Shapes.empty());
        }
    }
}
