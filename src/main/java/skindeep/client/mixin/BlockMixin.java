package skindeep.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import skindeep.client.FaceRenderer;

@Mixin(Block.class)
public class BlockMixin {
	@Inject(method = "shouldRenderFace*", at = @At("HEAD"), cancellable = true)
	private static void skindeep$showFaces(
		CallbackInfoReturnable<Boolean> cir,
		//? if <26
		@Local(argsOnly = true, ordinal = 0) BlockPos pos,
		@Local(argsOnly = true) Direction side
	) {
		Boolean draw = FaceRenderer.shouldDrawSide(/*? if <26 {*/pos, /*?}*/side);
		if (draw != null) {
			cir.setReturnValue(draw);
		}
	}
}
