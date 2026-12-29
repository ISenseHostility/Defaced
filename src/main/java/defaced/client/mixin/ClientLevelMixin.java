package defaced.client.mixin;

import defaced.ClientFaces;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {
	/** Otherwise faces would turn up at the same coordinates in the next world or dimension. */
	@Inject(method = "<init>", at = @At("TAIL"))
	private void defaced$startEmpty(CallbackInfo ci) {
		ClientFaces.clear();
	}

	/**
	 * After a long teleport the game keeps the chunks it has left without saying so. When one of them is sent again, the
	 * faces it has now come right after it, and any that were peeled in the meantime have to go.
	 */
	@Inject(method = "onChunkLoaded", at = @At("HEAD"))
	private void defaced$forgetOldFaces(ChunkPos pos, CallbackInfo ci) {
		ClientFaces.forgetChunk((ClientLevel) (Object) this, pos);
	}

	@Inject(method = "unload", at = @At("HEAD"))
	private void defaced$forgetFaces(LevelChunk chunk, CallbackInfo ci) {
		ClientFaces.forgetChunk((ClientLevel) (Object) this, chunk.getPos());
	}
}
