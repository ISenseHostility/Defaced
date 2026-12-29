//? if >=26 {
/*package skindeep.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.client.BlankFaceLayer;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
	@Inject(
		method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
		at = @At("TAIL")
	)
	private void skindeep$noteFace(CallbackInfo ci, @Local(argsOnly = true) LivingEntity entity, @Local(argsOnly = true) LivingEntityRenderState state) {
		((BlankFaceLayer.State) state).skindeep$setBlank(BlankFaceLayer.isBlank(entity));
	}
}
*///?}
