//? if sodium {
package skindeep.client.sodium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.model.light.data.LightDataAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skindeep.ClientFaces;
import skindeep.client.FaceRenderer;

/** The same change as ChunkRegionMixin. Sodium also takes it for granted that the inside of a solid block is dark. */
@Mixin(value = LightDataAccess.class, remap = false)
public class LightDataAccessMixin {
	//? if >=26 {
	/*@WrapOperation(method = "compute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender()Z"))
	private boolean skindeep$windowsAreNotSolid(BlockState state, Operation<Boolean> original, @Local BlockPos pos) {
		return original.call(state) && ClientFaces.windowSide(pos) == null;
	}

	@WrapOperation(
		method = "compute",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightCoords(Lnet/minecraft/client/renderer/LevelRenderer$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I")
	)
	private int skindeep$lightWindows(
		net.minecraft.client.renderer.LevelRenderer.BrightnessGetter brightness, net.minecraft.world.level.BlockAndLightGetter level,
		BlockState state, BlockPos pos, Operation<Integer> original
	) {
		return original.call(brightness, level, state, FaceRenderer.lightSource(pos));
	}
	*///?} else {
	@WrapOperation(
		method = "compute",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z", remap = true)
	)
	private boolean skindeep$windowsAreNotSolid(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Operation<Boolean> original) {
		return original.call(state, level, pos) && ClientFaces.windowSide(pos) == null;
	}

	//? if >=1.21 || forge {
	@WrapOperation(
		method = "compute",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I", remap = true)
	)
	private int skindeep$lightWindows(BlockAndTintGetter level, BlockState state, BlockPos pos, Operation<Integer> original) {
		return original.call(level, state, FaceRenderer.lightSource(pos));
	}
	//?} else {
	/*@WrapOperation(
		method = "compute",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/BlockAndTintGetter;getBrightness(Lnet/minecraft/world/level/LightLayer;Lnet/minecraft/core/BlockPos;)I", remap = true)
	)
	private int skindeep$lightWindows(BlockAndTintGetter level, LightLayer layer, BlockPos pos, Operation<Integer> original) {
		return original.call(level, layer, FaceRenderer.lightSource(pos));
	}
	*///?}
	//?}
}
//?}
