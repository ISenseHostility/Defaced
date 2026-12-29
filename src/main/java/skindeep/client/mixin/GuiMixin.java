package skindeep.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.client.SkinDeepClient;

@Mixin(Gui.class)
public class GuiMixin {
	/** Drawn along with the icons for potion effects, whether or not there are any. */
	@Inject(method = /*? if >=26 {*//*"extractEffects"*//*?} else {*/"renderEffects"/*?}*/, at = @At("HEAD"))
	private void skindeep$drawFacelessIcon(CallbackInfo ci, @Local(argsOnly = true) GuiGraphics graphics) {
		SkinDeepClient.drawFacelessIcon(graphics);
	}
}
