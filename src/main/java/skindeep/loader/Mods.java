package skindeep.loader;

/** Asked while the game is still starting, so this must not touch any of the game's own classes. */
public final class Mods {
	private Mods() {
	}

	public static boolean isInstalled(String id) {
		//? if fabric {
		return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(id);
		//?} elif forge && >=26 {
		/*return net.minecraftforge.fml.loading.LoadingModList.getModFileById(id) != null;
		*///?} elif forge {
		/*return net.minecraftforge.fml.loading.LoadingModList.get().getModFileById(id) != null;
		*///?} elif >=26 {
		/*return net.neoforged.fml.loading.FMLLoader.getCurrent().getLoadingModList().getModFileById(id) != null;
		*///?} else {
		/*return net.neoforged.fml.loading.LoadingModList.get().getModFileById(id) != null;
		*///?}
	}
}
