//? if forge {
/*package defaced.loader.forge;

import defaced.ModContent;
import defaced.client.DefacedClient;
import defaced.client.TheBlankRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;

final class DefacedForgeClient {
	private DefacedForgeClient() {
	}

	//? if >=26 {
	static void start(net.minecraftforge.eventbus.api.bus.BusGroup bus) {
		EntityRenderersEvent.RegisterRenderers.BUS.addListener(event -> event.registerEntityRenderer(ModContent.THE_BLANK, TheBlankRenderer::new));
	}
	//?} else {
	static void start(net.minecraftforge.eventbus.api.IEventBus bus) {
		bus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ModContent.THE_BLANK, TheBlankRenderer::new));
		bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event) -> event.enqueueWork(DefacedClient::registerItemProperties));
	}
	//?}
}
*///?}
