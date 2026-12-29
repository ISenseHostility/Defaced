package skindeep.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skindeep.MobFaces;

@Mixin(TargetingConditions.class)
public class TargetingConditionsMixin {
	/** Stops faceless mobs from turning to look at people. Attacking is covered by {@link LivingEntityMixin}. */
	@ModifyReturnValue(method = "test", at = @At("RETURN"))
	private boolean skindeep$cannotSee(boolean sees, @Local(argsOnly = true, ordinal = 0) @Nullable LivingEntity mob) {
		return sees && (mob == null || MobFaces.lost(mob) == null);
	}
}
