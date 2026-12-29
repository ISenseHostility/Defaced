package defaced.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import defaced.MobFaces;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RangedAttackGoal.class)
public class RangedAttackGoalMixin {
	@Shadow
	@Final
	private Mob mob;
	@Shadow
	@Nullable
	private LivingEntity target;

	/** A drowned with a trident would otherwise keep following whoever it was last throwing at. */
	@ModifyReturnValue(method = "canContinueToUse", at = @At("RETURN"))
	private boolean defaced$loseSight(boolean carryOn) {
		return carryOn && target != null && !MobFaces.cannotSee(mob, target);
	}
}
