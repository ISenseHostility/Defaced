package defaced.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import defaced.client.DefacedClient;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(/*? if >=26.4 {*//*net.minecraft.client.gui.Hud*//*?} else {*/net.minecraft.client.gui.Gui/*?}*/.class)
public class GuiMixin {
	/** Drawn along with the icons for potion effects, whether or not there are any. */
	@Inject(method = /*? if >=26 {*//*"extractEffects"*//*?} else {*/"renderEffects"/*?}*/, at = @At("HEAD"))
	private void defaced$drawFacelessIcon(CallbackInfo ci, @Local(argsOnly = true) GuiGraphics graphics) {
		DefacedClient.drawFacelessIcon(graphics);
	}
}
