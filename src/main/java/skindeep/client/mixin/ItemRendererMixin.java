//? if <26 {
package skindeep.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.ModContent;
import skindeep.client.PlayerFaceRenderer;

/** This is what draws items without a normal model, such as heads and banners. */
@Mixin(BlockEntityWithoutLevelRenderer.class)
public class ItemRendererMixin {
	@Inject(method = "renderByItem", at = @At("HEAD"), cancellable = true)
	private void skindeep$drawPlayerFace(ItemStack stack, ItemDisplayContext mode, PoseStack pose, MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
		if (stack.is(ModContent.PLAYER_FACE)) {
			PlayerFaceRenderer.render(stack, pose, buffers, light, overlay);
			ci.cancel();
		}
	}
}
//?}
