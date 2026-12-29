//? if >=26 {
/*package skindeep.client.mixin;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import skindeep.client.BlankFaceLayer;

@Mixin(LivingEntityRenderState.class)
public class LivingEntityRenderStateMixin implements BlankFaceLayer.State {
	@Unique
	private boolean skindeep$blank;

	@Override
	public boolean skindeep$isBlank() {
		return skindeep$blank;
	}

	@Override
	public void skindeep$setBlank(boolean blank) {
		skindeep$blank = blank;
	}
}
*///?}
