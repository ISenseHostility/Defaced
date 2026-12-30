//? if sodium {
package defaced.client.sodium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import defaced.ClientFaces;
import defaced.client.FaceRenderer;
import defaced.client.sodium.ShaderTags;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildOutput;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.tasks.ChunkBuilderMeshingTask;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.DefaultMaterials;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.Material;
import net.caffeinemc.mods.sodium.client.world.LevelSlice;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The same two changes as SectionCompilerMixin, for Sodium's own way of building chunks. */
@Mixin(value = ChunkBuilderMeshingTask.class, remap = false)
public class ChunkBuilderMeshingTaskMixin {
	@Unique
	private static final String EXECUTE = "execute(Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildContext;Lnet/caffeinemc/mods/sodium/client/util/task/CancellationToken;)Lnet/caffeinemc/mods/sodium/client/render/chunk/compile/ChunkBuildOutput;";

	//? if >=26 {
	/*@WrapOperation(method = EXECUTE, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender()Z"))
	private boolean defaced$seeThroughWindows(BlockState state, Operation<Boolean> original, @Local(ordinal = 0) BlockPos.MutableBlockPos pos) {
		return original.call(state) && ClientFaces.windowSide(pos) == null;
	}
	*///?} else {
	@WrapOperation(
		method = EXECUTE,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z", remap = true)
	)
	private boolean defaced$seeThroughWindows(BlockState state, net.minecraft.world.level.BlockGetter slice, BlockPos pos, Operation<Boolean> original) {
		return original.call(state, slice, pos) && ClientFaces.windowSide(pos) == null;
	}
	//?}

	//? if >=1.21 {
	@Inject(
		method = EXECUTE,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getRenderShape()Lnet/minecraft/world/level/block/RenderShape;", remap = true)
	)
	private void defaced$drawFaces(
		CallbackInfoReturnable<ChunkBuildOutput> cir, @Local ChunkBuildBuffers buffers, @Local LevelSlice slice,
		@Local net.caffeinemc.mods.sodium.client.render.chunk.translucent_sorting.TranslucentGeometryCollector sorter,
		@Local(ordinal = 0) BlockPos.MutableBlockPos pos
	) {
		if (!ClientFaces.at(pos).isEmpty()) {
			FaceRenderer.render(slice, pos, (block, sprite) -> {
				// Shader packs can move glass to the layer where they draw reflections. Then the panes have to go there too.
				//? if >=26 {
				/*Material material = block.is(Blocks.GLASS) && ShaderTags.isTranslucent(block.getBlock()) ? DefaultMaterials.TRANSLUCENT : DefaultMaterials.CUTOUT_MIPPED;
				*///?} else {
				Material material = block.is(Blocks.GLASS) ? DefaultMaterials.forBlockState(block) : DefaultMaterials.forRenderLayer(net.minecraft.client.renderer.RenderType.cutout());
				//?}
				var faces = buffers./*? if >=26.4 {*//*asVanillaSectionBuilder*//*?} else {*/get(material).asFallbackVertexConsumer/*?}*/(material, sorter);
				ShaderTags.drawing(buffers, faces, block, pos);
				return faces;
			});
		}
	}
	//?} else {
	/*/^* This is when Iris knows which position it is at, and before it forgets about it again. ^/
	@Inject(
		method = EXECUTE,
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFluidState()Lnet/minecraft/world/level/material/FluidState;", remap = true)
	)
	private void defaced$drawFaces(
		CallbackInfoReturnable<ChunkBuildOutput> cir, @Local ChunkBuildBuffers buffers, @Local LevelSlice slice,
		@Local(ordinal = 0) BlockPos.MutableBlockPos pos
	) {
		if (!ClientFaces.at(pos).isEmpty()) {
			FaceRenderer.render(slice, pos, (block, sprite) -> {
				// Shader packs can move glass to the layer where they draw reflections. Then the panes have to go there too.
				Material material = block.is(Blocks.GLASS) ? DefaultMaterials.forRenderLayer(net.minecraft.client.renderer.ItemBlockRenderTypes.getChunkRenderType(block)) : DefaultMaterials.CUTOUT;
				ShaderTags.drawing(buffers, null, block, pos);
				return new defaced.client.sodium.OldQuads(buffers.get(material), material, sprite);
			});
		}
	}
	*///?}
}
//?}
