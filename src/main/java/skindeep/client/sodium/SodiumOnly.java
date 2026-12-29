//? if sodium {
package skindeep.client.sodium;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import skindeep.loader.Mods;

/** Applies the mixins next door only when Sodium is installed. Nothing else in the mod may touch Sodium's classes. */
public class SodiumOnly implements IMixinConfigPlugin {
	private final boolean installed = Mods.isInstalled(/*? if forge {*//*"embeddium"*//*?} else {*/"sodium"/*?}*/);

	@Override
	public boolean shouldApplyMixin(String target, String mixin) {
		return installed;
	}

	@Override
	public void onLoad(String mixinPackage) {
	}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public void acceptTargets(Set<String> mine, Set<String> others) {
	}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
	}

	@Override
	public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {
	}
}
//?}
