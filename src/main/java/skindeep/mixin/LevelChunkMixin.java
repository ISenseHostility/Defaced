package skindeep.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.ChunkFaces;
import skindeep.Faces;

@Mixin(LevelChunk.class)
public class LevelChunkMixin implements ChunkFaces.Owner {
	@Shadow
	@Final
	Level level;
	@Unique
	@Nullable
	private ChunkFaces skindeep$faces;

	@Override
	@Nullable
	public ChunkFaces skindeep$faces() {
		return skindeep$faces;
	}

	@Override
	public void skindeep$setFaces(@Nullable ChunkFaces faces) {
		skindeep$faces = faces;
	}

	@Inject(method = "setLoaded", at = @At("TAIL"))
	private void skindeep$loaded(boolean loaded, CallbackInfo ci) {
		if (level instanceof ServerLevel server) {
			if (loaded) {
				Faces.chunkLoaded(server, (LevelChunk) (Object) this);
			} else {
				Faces.chunkUnloaded(server, (LevelChunk) (Object) this);
			}
		}
	}
}
