package skindeep.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skindeep.blank.Faceless;

/** A pet doesn't recognise an owner who has lost their face: it won't take orders from them or come when they walk away. */
@Mixin(TamableAnimal.class)
public class TamableAnimalMixin {
	@ModifyReturnValue(method = "isOwnedBy", at = @At("RETURN"))
	private boolean skindeep$isStranger(boolean owned, LivingEntity entity) {
		return owned && !(entity instanceof Player player && Faceless.is(player));
	}

	//? if >=1.21 {
	@ModifyReturnValue(method = "unableToMoveToOwner", at = @At("RETURN"))
	private boolean skindeep$dontFollowStrangers(boolean unable) {
		return unable || ((TamableAnimal) (Object) this).getOwner() instanceof Player player && Faceless.is(player);
	}
	//?}
}
