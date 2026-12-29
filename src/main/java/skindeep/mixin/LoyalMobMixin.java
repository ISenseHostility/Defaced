package skindeep.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.blank.FacelessTargetGoal;

/** The mobs that turn on a player without a face. */
@Mixin({Wolf.class, Cat.class, IronGolem.class})
public abstract class LoyalMobMixin extends Mob {
	private LoyalMobMixin(EntityType<? extends Mob> type, Level level) {
		super(type, level);
	}

	@Inject(method = "registerGoals", at = @At("TAIL"))
	private void skindeep$turnOnTheFaceless(CallbackInfo info) {
		targetSelector.addGoal(0, new FacelessTargetGoal(this));
	}
}
