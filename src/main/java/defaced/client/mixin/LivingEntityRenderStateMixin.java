//? if >=26 {
/*package defaced.client.mixin;

import defaced.client.BlankFaceLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public class LivingEntityRenderStateMixin implements BlankFaceLayer.State {
	@Unique
	private boolean defaced$blank;

	@Override
	public boolean defaced$isBlank() {
		return defaced$blank;
	}

	@Override
	public void defaced$setBlank(boolean blank) {
		defaced$blank = blank;
	}
}
*///?}
