package skindeep.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.Faces;

/** Sends faces right after the chunk that they are in. */
//? if >=1.21 {
@Mixin(net.minecraft.server.network.PlayerChunkSender.class)
//?} else {
/*@Mixin(net.minecraft.server.level.ChunkMap.class)
*///?}
public class PlayerChunkSenderMixin {
	//? if >=1.21 {
	@Inject(method = "sendChunk", at = @At("TAIL"))
	private static void skindeep$sendFaces(CallbackInfo ci, @Local(argsOnly = true) net.minecraft.server.network.ServerGamePacketListenerImpl connection, @Local(argsOnly = true) LevelChunk chunk) {
		Faces.sendChunk(connection.player, chunk);
	}
	//?} else {
	/*@Inject(method = "playerLoadedChunk", at = @At("TAIL"))
	private void skindeep$sendFaces(CallbackInfo ci, @Local(argsOnly = true) net.minecraft.server.level.ServerPlayer player, @Local(argsOnly = true) LevelChunk chunk) {
		Faces.sendChunk(player, chunk);
	}
	*///?}
}
