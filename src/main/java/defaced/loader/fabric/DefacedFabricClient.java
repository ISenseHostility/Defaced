//? if fabric {
package defaced.loader.fabric;

import defaced.FaceSync;
import defaced.ModContent;
import defaced.client.DefacedClient;
import defaced.client.TheBlankRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public final class DefacedFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		//? if >=1.21 {
		ClientPlayNetworking.registerGlobalReceiver(FaceSync.TYPE, (sync, context) -> DefacedClient.receive(sync));
		//?} else {
		/*ClientPlayNetworking.registerGlobalReceiver(DefacedFabric.FACES, (client, handler, buffer, sender) -> {
			FaceSync sync = FaceSync.read(buffer);
			client.execute(() -> DefacedClient.receive(sync));
		});
		*///?}
		EntityRendererRegistry.register(ModContent.THE_BLANK, TheBlankRenderer::new);
		//? if <26
		DefacedClient.registerItemProperties();
	}
}
//?}
