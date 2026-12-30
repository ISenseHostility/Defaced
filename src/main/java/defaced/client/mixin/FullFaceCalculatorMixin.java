//? if neoforge && >=26.4 {
/*package defaced.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import defaced.ClientFaces;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/^*
 * NeoForge's own smooth lighting, which leaves out the light of blocks that light can't get through. It first looks at the
 * eight blocks around the one in front of a side, and then at that one. It is not essential, so it is left out if this ever
 * changes.
 ^/
@Pseudo
@Mixin(targets = "net.neoforged.neoforge.client.model.ao.FullFaceCalculator", remap = false)
public class FullFaceCalculatorMixin {
	@Unique
	private static final String IS_PERMEABLE = "Lnet/minecraft/world/level/block/state/BlockState;isLightPermeable()Z";
	@Unique
	private static final String GET_STATE = "Lnet/minecraft/client/renderer/block/BlockAndTintGetter;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;";

	@Shadow
	@Final
	BlockPos.MutableBlockPos scratchPos;

	@WrapOperation(
		method = "calculateFaceUncached", require = 0, at = @At(value = "INVOKE", target = IS_PERMEABLE),
		slice = @Slice(to = @At(value = "INVOKE", target = GET_STATE, ordinal = 8))
	)
	private boolean defaced$lightWindowsAround(BlockState neighbour, Operation<Boolean> original) {
		return original.call(neighbour) || ClientFaces.windowSide(scratchPos) != null;
	}

	@WrapOperation(
		method = "calculateFaceUncached", require = 0, at = @At(value = "INVOKE", target = IS_PERMEABLE),
		slice = @Slice(from = @At(value = "INVOKE", target = GET_STATE, ordinal = 8))
	)
	private boolean defaced$lightWindowInFront(BlockState front, Operation<Boolean> original, @Local(ordinal = 1) BlockPos samplePos) {
		return original.call(front) || ClientFaces.windowSide(samplePos) != null;
	}
}
*///?}
