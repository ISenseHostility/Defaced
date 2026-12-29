package skindeep.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skindeep.ClientFaces;

@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateBaseMixin {
	/**
	 * Smooth lighting darkens whatever is next to a solid block. A window is as clear as glass, or its insides would be
	 * nearly black. This changes the block's answer and not what the method returns, because Iris replaces the latter.
	 */
	@ModifyExpressionValue(
		method = "getShadeBrightness",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getShadeBrightness(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)F")
	)
	private float skindeep$noShadeInWindows(float brightness, @Local(argsOnly = true) BlockPos pos) {
		return brightness < 1.0F && ClientFaces.windowSide(pos) != null ? 1.0F : brightness;
	}

	//? if >=26 {
	/*/^* The renderers of Fabric and NeoForge don't spread light to anything that blocks the view. ^/
	@com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "isViewBlocking", at = @At("RETURN"))
	private boolean skindeep$seeThroughWindows(boolean blocks, @Local(argsOnly = true) BlockPos pos) {
		return blocks && ClientFaces.windowSide(pos) == null;
	}
	*///?}
}
