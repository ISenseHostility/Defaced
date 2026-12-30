//? if >=26.4 {
/*package defaced.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import defaced.ClientFaces;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/^* Smooth lighting doesn't spread light past anything that it can't get through. See BlockStateBaseMixin for older versions. ^/
@Mixin(BlockModelLighter.class)
public class BlockModelLighterMixin {
	@WrapOperation(
		method = "prepareQuadAmbientOcclusion",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isLightPermeable()Z")
	)
	private boolean defaced$lightGoesThroughWindows(BlockState corner, Operation<Boolean> original, @Local BlockPos.MutableBlockPos pos) {
		return original.call(corner) || ClientFaces.windowSide(pos) != null;
	}
}
*///?}
