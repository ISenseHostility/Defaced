package skindeep.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.FaceOwner;

@Mixin(PlayerList.class)
public class PlayerListMixin {
	/** Runs when a player joins, respawns or changes dimension. Their game starts over with a new player each time. */
	@Inject(method = "sendLevelInfo", at = @At("TAIL"))
	private void skindeep$rememberFace(ServerPlayer player, ServerLevel level, CallbackInfo ci) {
		FaceOwner.introduce(player, player);
	}
}
