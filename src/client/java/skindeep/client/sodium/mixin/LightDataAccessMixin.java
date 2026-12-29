package skindeep.client.sodium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caffeinemc.mods.sodium.client.model.light.data.LightDataAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skindeep.ClientFaces;
import skindeep.client.FaceRenderer;

/** The same change as RenderChunkRegionMixin. Sodium also takes it for granted that the inside of a solid block is dark. */
@Mixin(value = LightDataAccess.class, remap = false)
public class LightDataAccessMixin {
	@WrapOperation(
		method = "compute",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z", remap = true)
	)
	private boolean skindeep$windowsAreNotSolid(BlockState state, BlockGetter level, BlockPos pos, Operation<Boolean> original) {
		return original.call(state, level, pos) && ClientFaces.windowSide(pos) == null;
	}

	@WrapOperation(
		method = "compute",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I", remap = true)
	)
	private int skindeep$lightWindows(BlockAndTintGetter level, BlockState state, BlockPos pos, Operation<Integer> original) {
		return original.call(level, state, FaceRenderer.lightSource(pos));
	}
}
