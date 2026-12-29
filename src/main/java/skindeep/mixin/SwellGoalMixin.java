package skindeep.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.SwellGoal;
import net.minecraft.world.entity.monster.Creeper;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.MobFaces;

@Mixin(SwellGoal.class)
public class SwellGoalMixin {
	@Shadow
	@Final
	private Creeper creeper;
	@Shadow
	@Nullable
	private LivingEntity target;

	/** A hissing creeper keeps its own note of who it is hissing at. Vanilla puts the fuse out when that is empty. */
	@Inject(method = "tick", at = @At("HEAD"))
	private void skindeep$loseSight(CallbackInfo info) {
		if (target != null && MobFaces.cannotSee(creeper, target)) {
			target = null;
		}
	}
}
