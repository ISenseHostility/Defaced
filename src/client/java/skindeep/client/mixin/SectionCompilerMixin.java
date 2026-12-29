package skindeep.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.Map;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import skindeep.ClientFaces;
import skindeep.client.FaceRenderer;

@Mixin(SectionCompiler.class)
public abstract class SectionCompilerMixin {
	@Shadow
	private BufferBuilder getOrBeginLayer(Map<RenderType, BufferBuilder> layers, SectionBufferBuilderPack buffers, RenderType type) {
		throw new AssertionError();
	}

	/** Lets the game see past a wall that has a window in it, or it would skip drawing whatever is behind. */
	@WrapOperation(
		method = "compile",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z")
	)
	private boolean skindeep$seeThroughWindows(BlockState state, BlockGetter region, BlockPos pos, Operation<Boolean> original) {
		return original.call(state, region, pos) && ClientFaces.windowSide(pos) == null;
	}

	@Inject(
		method = "compile",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getRenderShape()Lnet/minecraft/world/level/block/RenderShape;")
	)
	private void skindeep$drawFaces(
		SectionPos section, RenderChunkRegion region, VertexSorting sorting, SectionBufferBuilderPack buffers,
		CallbackInfoReturnable<SectionCompiler.Results> cir,
		@Local(ordinal = 2) BlockPos pos, @Local Map<RenderType, BufferBuilder> layers
	) {
		if (!ClientFaces.at(pos).isEmpty()) {
			FaceRenderer.render(region, pos, block -> getOrBeginLayer(layers, buffers, RenderType.cutout()));
		}
	}
}
