package skindeep.mixin;

import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.FaceOwner;

@Mixin(ServerEntity.class)
public class ServerEntityMixin {
	@Shadow
	@Final
	private Entity entity;

	/** Someone comes close enough to see this entity. */
	@Inject(method = "addPairing", at = @At("TAIL"))
	private void skindeep$showFace(ServerPlayer player, CallbackInfo ci) {
		if (entity instanceof LivingEntity living) {
			FaceOwner.introduce(living, player);
		}
	}
}
