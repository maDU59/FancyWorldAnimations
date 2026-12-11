package fr.madu59.fwa.mixin.compat.embeddium;

import com.llamalad7.mixinextras.sugar.Local;
import fr.madu59.fwa.FancyWorldAnimationsClient;
import fr.madu59.fwa.rendering.AnimationRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
        targets = {"org/embeddedt/embeddium/api/render/chunk/BlockRenderContext"},
        remap = false,
        priority = 1001
)
public class BlockRenderContextMixin {

    @Shadow
    private BakedModel model;

    @Inject(
            method = {"update"},
            at = {@At("TAIL")}
    )
    private void fwa$update(CallbackInfo ci, @Local(argsOnly = true, ordinal = 0) BlockPos pos, @Local(argsOnly = true) BakedModel model, @Local(argsOnly = true) BlockState state) {
        if (FancyWorldAnimationsClient.shouldCancelBlockRendering(pos)) {
            this.model = AnimationRenderer.getInvisibleModel(model, state);
        }
    }

}

