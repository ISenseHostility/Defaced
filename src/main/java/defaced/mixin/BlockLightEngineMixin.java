package defaced.mixin;

import defaced.FaceLight;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BlockLightEngine.class)
public class BlockLightEngineMixin {
	/** Adds the light of glowing faces to the space in front of them. */
	@ModifyVariable(method = "getEmission", at = @At("STORE"), ordinal = 0)
	private int defaced$glow(int emission, long pos, BlockState state) {
		return Math.max(emission, FaceLight.in(((LightEngineAccessor) this).defaced$chunkSource().getLevel(), pos, state));
	}
}
