package skindeep.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skindeep.FaceLight;

@Mixin(BlockLightEngine.class)
public class BlockLightEngineMixin {
	/** Adds the light of glowing faces to the space in front of them. */
	@ModifyExpressionValue(
		method = "getEmission",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getLightEmission()I")
	)
	private int skindeep$glow(int emission, @Local(argsOnly = true) long pos, @Local(argsOnly = true) BlockState state) {
		return Math.max(emission, FaceLight.in(((LightEngineAccessor) this).skindeep$chunkSource().getLevel(), pos, state));
	}
}
