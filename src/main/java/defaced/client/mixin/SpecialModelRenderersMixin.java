//? if >=26 {
/*package defaced.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.serialization.MapCodec;
import defaced.Defaced;
import defaced.client.PlayerFaceRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^* Items without a normal model, such as heads and banners. ^/
@Mixin(SpecialModelRenderers.class)
public class SpecialModelRenderersMixin {
	//? if >=26.4 {
	@Inject(method = "bootstrap", at = @At("TAIL"))
	private static void defaced$addPlayerFace(CallbackInfo ci, @Local(argsOnly = true) net.minecraft.core.WritableRegistry<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> registry) {
		net.minecraft.core.Registry.register(registry, Defaced.id("player_face"), PlayerFaceRenderer.Unbaked.CODEC);
	}
	//?} else {
	@Shadow
	@Final
	private static ExtraCodecs.LateBoundIdMapper<ResourceLocation, MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> ID_MAPPER;

	@Inject(method = "bootstrap", at = @At("TAIL"))
	private static void defaced$addPlayerFace(CallbackInfo ci) {
		ID_MAPPER.put(Defaced.id("player_face"), PlayerFaceRenderer.Unbaked.CODEC);
	}
	//?}
}
*///?}
