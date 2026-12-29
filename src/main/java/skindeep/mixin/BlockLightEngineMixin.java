package skindeep.mixin;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import skindeep.FaceLight;

@Mixin(BlockLightEngine.class)
public class BlockLightEngineMixin {
	/** Adds the light of glowing faces to the space in front of them. */
	@ModifyVariable(method = "getEmission", at = @At("STORE"), ordinal = 0)
	private int skindeep$glow(int emission, long pos, BlockState state) {
		return Math.max(emission, FaceLight.in(((LightEngineAccessor) this).skindeep$chunkSource().getLevel(), pos, state));
	}
}
