package skindeep.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skindeep.MobFaces;

@Mixin(Mob.class)
public class MobMixin {
	/** Makes fooled mobs lose a target they already had, or were given by an angry friend. */
	@Nullable
	@ModifyReturnValue(method = "getTarget", at = @At("RETURN"))
	private LivingEntity skindeep$loseSight(@Nullable LivingEntity target) {
		return target != null && MobFaces.cannotSee((Mob) (Object) this, target) ? null : target;
	}
}
