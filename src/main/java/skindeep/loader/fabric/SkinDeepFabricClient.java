//? if fabric {
package skindeep.loader.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import skindeep.FaceSync;
import skindeep.ModContent;
import skindeep.client.SkinDeepClient;
import skindeep.client.TheBlankRenderer;

public final class SkinDeepFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		//? if >=1.21 {
		ClientPlayNetworking.registerGlobalReceiver(FaceSync.TYPE, (sync, context) -> SkinDeepClient.receive(sync));
		//?} else {
		/*ClientPlayNetworking.registerGlobalReceiver(SkinDeepFabric.FACES, (client, handler, buffer, sender) -> {
			FaceSync sync = FaceSync.read(buffer);
			client.execute(() -> SkinDeepClient.receive(sync));
		});
		*///?}
		EntityRendererRegistry.register(ModContent.THE_BLANK, TheBlankRenderer::new);
		//? if <26
		SkinDeepClient.registerItemProperties();
	}
}
//?}
