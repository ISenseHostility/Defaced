//? if >=26 {
/*package defaced.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import defaced.blank.Faceless;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/^* A golem that a player built can't attack any player, unless it doesn't recognise them. ^/
@Mixin(IronGolem.class)
public class IronGolemMixin {
	@ModifyExpressionValue(method = "canAttack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/golem/IronGolem;isPlayerCreated()Z"))
	private boolean defaced$builtByStrangers(boolean built, LivingEntity target) {
		return built && !(target instanceof Player player && Faceless.is(player));
	}
}
*///?}
