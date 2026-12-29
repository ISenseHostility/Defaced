package skindeep.client.mixin;

import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import org.spongepowered.asm.mixin.Mixin;
import skindeep.client.FaceRenderer;

/**
 * Lights the inside of windows. This is the world as seen by whatever draws the chunks, which is not always vanilla: Fabric
 * API brings its own renderer, and for smooth lighting that one reads the light from here and nowhere else.
 */
@Mixin(RenderChunkRegion.class)
public abstract class RenderChunkRegionMixin implements BlockAndTintGetter {
	@Override
	public int getBrightness(LightLayer layer, BlockPos pos) {
		return getLightEngine().getLayerListener(layer).getLightValue(FaceRenderer.lightSource(pos));
	}
}
