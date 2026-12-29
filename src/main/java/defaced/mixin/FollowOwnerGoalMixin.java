//? if <1.21 {
/*package defaced.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import defaced.blank.Faceless;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/^* See TamableAnimalMixin, which does this in newer versions. ^/
@Mixin(FollowOwnerGoal.class)
public class FollowOwnerGoalMixin {
	@Shadow
	@Final
	private TamableAnimal tamable;

	@ModifyReturnValue(method = "unableToMove", at = @At("RETURN"))
	private boolean defaced$dontFollowStrangers(boolean unable) {
		return unable || tamable.getOwner() instanceof Player player && Faceless.is(player);
	}
}
*///?}
