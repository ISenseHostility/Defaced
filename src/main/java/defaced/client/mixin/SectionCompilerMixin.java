//? if >=1.21 {
package defaced.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
//? if >=26.4 {
/*import com.mojang.blaze3d.vertex.SectionBufferBuilder;
*///?} else
import com.mojang.blaze3d.vertex.BufferBuilder;
import defaced.ClientFaces;
import defaced.client.FaceRenderer;
import java.util.Map;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=26 {
/*import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
*///?} else
import net.minecraft.client.renderer.RenderType;

@Mixin(SectionCompiler.class)
public abstract class SectionCompilerMixin {
	/** Up to 26.1.2, Forge has another map before the one with the layers. NeoForge has another method by the name of compile. */
	@Unique
	private static final int LAYERS = /*? if forge && <26.4 {*//*1*//*?} else {*/0/*?}*/;

	@Shadow
	private /*? if >=26.4 {*//*SectionBufferBuilder*//*?} else {*/BufferBuilder/*?}*/ getOrBeginLayer(
		Map</*? if >=26 {*//*ChunkSectionLayer*//*?} else {*/RenderType/*?}*/, /*? if >=26.4 {*//*SectionBufferBuilder*//*?} else {*/BufferBuilder/*?}*/> layers, SectionBufferBuilderPack buffers,
		/*? if >=26 {*//*ChunkSectionLayer*//*?} else {*/RenderType/*?}*/ type
	) {
		throw new AssertionError();
	}

	/** Lets the game see past a wall that has a window in it, or it would skip drawing whatever is behind. */
	//? if >=26 {
	/*@WrapOperation(method = "compile*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender()Z"))
	private boolean defaced$seeThroughWindows(BlockState state, Operation<Boolean> original, @Local(ordinal = 2) BlockPos pos) {
		return original.call(state) && ClientFaces.windowSide(pos) == null;
	}
	*///?} else {
	@WrapOperation(
		method = "compile*",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z")
	)
	private boolean defaced$seeThroughWindows(BlockState state, net.minecraft.world.level.BlockGetter region, BlockPos pos, Operation<Boolean> original) {
		return original.call(state, region, pos) && ClientFaces.windowSide(pos) == null;
	}
	//?}

	@Inject(
		method = "compile*",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getRenderShape()Lnet/minecraft/world/level/block/RenderShape;")
	)
	private void defaced$drawFaces(
		CallbackInfoReturnable<SectionCompiler.Results> cir, @Local(argsOnly = true) RenderChunkRegion region,
		@Local(argsOnly = true) SectionBufferBuilderPack buffers, @Local(ordinal = 2) BlockPos pos,
		@Local(ordinal = LAYERS) Map</*? if >=26 {*//*ChunkSectionLayer*//*?} else {*/RenderType/*?}*/, /*? if >=26.4 {*//*SectionBufferBuilder*//*?} else {*/BufferBuilder/*?}*/> layers
	) {
		//? if >=26
		/*FaceRenderer.drawing(pos);*/
		if (!ClientFaces.at(pos).isEmpty()) {
			FaceRenderer.render(region, pos, (block, sprite) -> getOrBeginLayer(layers, buffers, /*? if >=26 {*//*ChunkSectionLayer.CUTOUT*//*?} else {*/RenderType.cutout()/*?}*/));
		}
	}

	//? if >=26 {
	/*@Inject(method = "compile*", at = @At("RETURN"))
	private void defaced$done(CallbackInfoReturnable<SectionCompiler.Results> cir) {
		FaceRenderer.drawing(null);
	}
	*///?}
}
//?}
