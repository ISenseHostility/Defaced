package skindeep;

import net.minecraft.resources.ResourceLocation;

/** What every loader shares. Each loader's own entry point is in {@link skindeep.loader}. */
public final class SkinDeep {
	public static final String MOD_ID = "skindeep";

	private SkinDeep() {
	}

	/** The name of something in the game itself. */
	public static ResourceLocation vanilla(String path) {
		//? if >=1.21 {
		return ResourceLocation.withDefaultNamespace(path);
		//?} else {
		/*return new ResourceLocation(path);
		*///?}
	}

	public static ResourceLocation id(String path) {
		//? if >=1.21 {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
		//?} else {
		/*return new ResourceLocation(MOD_ID, path);
		*///?}
	}
}
