package skindeep.client.sodium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildContext;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.DefaultMaterials;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.Material;
import net.caffeinemc.mods.sodium.client.render.chunk.translucent_sorting.TranslucentGeometryCollector;
import net.caffeinemc.mods.sodium.client.util.task.CancellationToken;
import net.caffeinemc.mods.sodium.client.world.LevelSlice;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import skindeep.ClientFaces;
import skindeep.client.FaceRenderer;
import skindeep.client.sodium.ShaderTags;

/** The same two changes as SectionCompilerMixin, for Sodium's own way of building chunks. */
@Mixin(value = ChunkBuilderMeshingTask.class, remap = false)
public class ChunkBuilderMeshingTaskMixin {
	private static final String EXECUTE = "execute(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lnet/caffeinemc/mods/sodium/client/util/task/CancellationToken;)Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;";

	@WrapOperation(
		method = EXECUTE,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z", remap = true)
	)
	private boolean skindeep$seeThroughWindows(BlockState state, BlockGetter slice, BlockPos pos, Operation<Boolean> original) {
		return original.call(state, slice, pos) && ClientFaces.windowSide(pos) == null;
	}

	@Inject(
		method = EXECUTE,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getRenderShape()Lnet/minecraft/world/level/block/RenderShape;", remap = true)
	)
	private void skindeep$drawFaces(
		ChunkBuildContext context, CancellationToken cancellation, CallbackInfoReturnable<ChunkBuildOutput> cir,
		@Local ChunkBuildBuffers buffers, @Local LevelSlice slice, @Local TranslucentGeometryCollector sorter,
		@Local(ordinal = 0) BlockPos.MutableBlockPos pos
	) {
		if (!ClientFaces.at(pos).isEmpty()) {
			FaceRenderer.render(slice, pos, block -> {
				// Shader packs can move glass to the layer where they draw reflections. Then the panes have to go there too.
				Material material = block.is(Blocks.GLASS) ? DefaultMaterials.forBlockState(block) : DefaultMaterials.forRenderLayer(RenderType.cutout());
				VertexConsumer faces = buffers.get(material).asFallbackVertexConsumer(material, sorter);
				ShaderTags.drawing(faces, block, pos);
				return faces;
			});
		}
	}
}
