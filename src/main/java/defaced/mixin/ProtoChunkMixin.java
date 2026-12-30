//? if >=26 {
/*package defaced.mixin;

import defaced.ChunkFaces;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/^*
 * An unfinished chunk. Since 26.4 the game takes every chunk from an older version for one, and finishes it again. It carries
 * the faces until then, when {@link LevelChunkMixin} takes them over.
 ^/
@Mixin(ProtoChunk.class)
public class ProtoChunkMixin implements ChunkFaces.Owner {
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
}
*///?}
