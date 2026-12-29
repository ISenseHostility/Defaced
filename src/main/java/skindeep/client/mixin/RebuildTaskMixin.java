//? if <1.21 {
/*package skindeep.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Set;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import skindeep.ClientFaces;
import skindeep.client.FaceRenderer;

/^* SectionCompilerMixin for versions that don't have a section compiler. ^/
@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
public class RebuildTaskMixin {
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
		CallbackInfoReturnable<?> cir, @Local(argsOnly = true) ChunkBufferBuilderPack buffers, @Local RenderChunkRegion region,
		@Local(ordinal = 2) BlockPos pos, @Local Set<RenderType> layers
	) {
		if (!ClientFaces.at(pos).isEmpty()) {
			FaceRenderer.render(region, pos, (block, sprite) -> {
				BufferBuilder buffer = buffers.builder(RenderType.cutout());
				if (layers.add(RenderType.cutout())) {
					buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
				}
				return buffer;
			});
		}
	}
}
*///?}
