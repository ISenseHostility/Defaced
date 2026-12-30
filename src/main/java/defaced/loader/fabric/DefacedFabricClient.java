//? if fabric {
package defaced.loader.fabric;

import defaced.FaceSync;
import defaced.ModContent;
import defaced.client.DefacedClient;
import defaced.client.TheBlankRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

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
		//? if >=26.4 {
		/*net.minecraft.core.Registry.register(net.minecraft.client.core.registries.BuiltInClientRegistries.ENTITY_RENDERER, defaced.Defaced.id("the_blank"),
			(net.minecraft.client.renderer.entity.EntityRendererProvider<defaced.blank.TheBlank>) TheBlankRenderer::new);
		*///?} else {
		net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(ModContent.THE_BLANK, TheBlankRenderer::new);
		//?}
		//? if <26
		DefacedClient.registerItemProperties();
	}
}
//?}
