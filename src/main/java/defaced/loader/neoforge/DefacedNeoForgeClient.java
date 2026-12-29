//? if neoforge {
/*package defaced.loader.neoforge;

import defaced.ModContent;
import defaced.client.DefacedClient;
import defaced.client.TheBlankRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

final class DefacedNeoForgeClient {
	private DefacedNeoForgeClient() {
	}

	static void start(IEventBus bus) {
		bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ModContent.THE_BLANK, TheBlankRenderer::new));
		//? if >=26 {
		bus.addListener((net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent event) ->
			event.register(defaced.FaceSync.TYPE, (sync, context) -> DefacedClient.receive(sync)));
		//?} else {
		bus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(DefacedClient::registerItemProperties));
		//?}
	}
}
*///?}
