package defaced.mixin;

import defaced.ChunkFaces;
import defaced.Faces;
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

@Mixin(LevelChunk.class)
public class LevelChunkMixin implements ChunkFaces.Owner {
	@Shadow
	@Final
	Level level;
	@Unique
	@Nullable
	private ChunkFaces defaced$faces;

	@Override
	@Nullable
	public ChunkFaces defaced$faces() {
		return defaced$faces;
	}

	@Override
	public void defaced$setFaces(@Nullable ChunkFaces faces) {
		defaced$faces = faces;
	}

	//? if >=26 {
	/*@Inject(
		method = "<init>(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ProtoChunk;Lnet/minecraft/world/level/chunk/LevelChunk$PostLoadProcessor;)V",
		at = @At("TAIL")
	)
	private void defaced$finished(ServerLevel level, net.minecraft.world.level.chunk.ProtoChunk unfinished, LevelChunk.PostLoadProcessor postLoad, CallbackInfo ci) {
		defaced$faces = ((ChunkFaces.Owner) unfinished).defaced$faces();
	}
	*///?}

	@Inject(method = "setLoaded", at = @At("TAIL"))
	private void defaced$loaded(boolean loaded, CallbackInfo ci) {
		if (level instanceof ServerLevel server) {
			if (loaded) {
				Faces.chunkLoaded(server, (LevelChunk) (Object) this);
			} else {
				Faces.chunkUnloaded(server, (LevelChunk) (Object) this);
			}
		}
	}
}
