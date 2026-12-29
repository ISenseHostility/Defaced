package skindeep.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import skindeep.FaceOwner;
import skindeep.MobFace;
import skindeep.MobFaces;

@Mixin(Mob.class)
public class MobMixin {
	@Unique
	private static final String CONVERT =
		//? if >=26 {
		/*"convertTo(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/ConversionParams;Lnet/minecraft/world/entity/EntitySpawnReason;Lnet/minecraft/world/entity/ConversionParams$AfterConversion;)Lnet/minecraft/world/entity/Mob;";
		*///?} else {
		"convertTo";
		//?}

	/** Makes fooled mobs lose a target they already had, or were given by an angry friend. */
	@Nullable
	@ModifyReturnValue(method = "getTarget", at = @At("RETURN"))
	private LivingEntity skindeep$loseSight(@Nullable LivingEntity target) {
		return target != null && MobFaces.cannotSee((Mob) (Object) this, target) ? null : target;
	}

	/** A mob that turns into another one, like a drowning zombie, doesn't grow a new face. */
	@Inject(method = CONVERT, at = @At("RETURN"))
	private void skindeep$keepLoss(CallbackInfoReturnable<Mob> cir) {
		MobFace lost = MobFaces.lost((Mob) (Object) this);
		if (lost != null && cir.getReturnValue() != null) {
			FaceOwner.change(cir.getReturnValue(), lost, false);
		}
	}
}
