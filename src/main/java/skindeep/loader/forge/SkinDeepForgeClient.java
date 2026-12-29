//? if forge {
/*package skindeep.loader.forge;

import net.minecraftforge.client.event.EntityRenderersEvent;
import skindeep.ModContent;
import skindeep.client.SkinDeepClient;
import skindeep.client.TheBlankRenderer;

final class SkinDeepForgeClient {
	private SkinDeepForgeClient() {
	}

	//? if >=26 {
	static void start(net.minecraftforge.eventbus.api.bus.BusGroup bus) {
		EntityRenderersEvent.RegisterRenderers.BUS.addListener(event -> event.registerEntityRenderer(ModContent.THE_BLANK, TheBlankRenderer::new));
	}
	//?} else {
	static void start(net.minecraftforge.eventbus.api.IEventBus bus) {
		bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ModContent.THE_BLANK, TheBlankRenderer::new));
		bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(SkinDeepClient::registerItemProperties));
	}
	//?}
}
*///?}
