//? if neoforge {
/*package skindeep.loader.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import skindeep.ModContent;
import skindeep.client.SkinDeepClient;
import skindeep.client.TheBlankRenderer;

final class SkinDeepNeoForgeClient {
	private SkinDeepNeoForgeClient() {
	}

	static void start(IEventBus bus) {
		bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ModContent.THE_BLANK, TheBlankRenderer::new));
		//? if >=26 {
		bus.addListener((net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent event) ->
			event.register(skindeep.FaceSync.TYPE, (sync, context) -> SkinDeepClient.receive(sync)));
		//?} else {
		bus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(SkinDeepClient::registerItemProperties));
		//?}
	}
}
*///?}
