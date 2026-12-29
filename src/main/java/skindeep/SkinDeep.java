package skindeep;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.resources.ResourceLocation;

public class SkinDeep implements ModInitializer {
	public static final String MOD_ID = "skindeep";

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModContent.register();
		PayloadTypeRegistry.playS2C().register(FaceSync.TYPE, FaceSync.STREAM_CODEC);
		Faces.registerEvents();
		FaceInteractions.register();
	}
}
