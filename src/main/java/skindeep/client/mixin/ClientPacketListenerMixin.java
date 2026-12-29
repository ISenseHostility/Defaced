package skindeep.client.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.ClientFaces;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
	/** Called on leaving a world, for whatever reason. Without this the faces would keep all of it in memory. */
	@Inject(method = "close", at = @At("HEAD"))
	private void skindeep$forgetEverything(CallbackInfo ci) {
		ClientFaces.clear();
	}
}
