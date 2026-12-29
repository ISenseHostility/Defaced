//? if sodium {
package skindeep.client.sodium.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import skindeep.client.FaceRenderer;

/** The same change as BlockMixin. Sodium decides for itself which sides of a block are hidden. */
//? if >=26 {
/*@Mixin(value = net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext.class, remap = false)
*///?} else {
@Mixin(value = net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.BlockOcclusionCache.class, remap = false)
//?}
public class BlockOcclusionCacheMixin {
	//? if >=26 {
	/*@Shadow
	protected BlockPos pos;
	*///?}

	@Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true)
	private void skindeep$showFaces(CallbackInfoReturnable<Boolean> cir, @Local(argsOnly = true) Direction side/*? if <26 {*/, @Local(argsOnly = true) BlockPos pos/*?}*/) {
		Boolean draw = FaceRenderer.shouldDrawSide(pos, side);
		if (draw != null) {
			cir.setReturnValue(draw);
		}
	}
}
//?}
