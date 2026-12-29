package skindeep.client.sodium.mixin;

import net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockOcclusionCache;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import skindeep.client.FaceRenderer;

/** The same change as BlockMixin. Sodium decides for itself which sides of a block are hidden. */
@Mixin(value = BlockOcclusionCache.class, remap = false)
public class BlockOcclusionCacheMixin {
	@Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true)
	private void skindeep$showFaces(BlockState state, BlockGetter level, BlockPos pos, Direction side, CallbackInfoReturnable<Boolean> cir) {
		Boolean draw = FaceRenderer.shouldDrawSide(pos, side);
		if (draw != null) {
			cir.setReturnValue(draw);
		}
	}
}
