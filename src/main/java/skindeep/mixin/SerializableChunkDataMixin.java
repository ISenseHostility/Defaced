//? if >=26 {
/*package skindeep.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import skindeep.ChunkFaces;

/^*
 * Saves faces with their chunk. The game takes a snapshot of the chunk, which it writes to disk on another thread later on,
 * so the faces have to be in that snapshot.
 ^/
@Mixin(SerializableChunkData.class)
public class SerializableChunkDataMixin {
	@Unique
	@Nullable
	private CompoundTag skindeep$faces;

	@ModifyReturnValue(method = "copyOf", at = @At("RETURN"))
	private static SerializableChunkData skindeep$snapshot(SerializableChunkData data, @Local(argsOnly = true) ChunkAccess chunk) {
		if (chunk instanceof LevelChunk done) {
			CompoundTag faces = new CompoundTag();
			ChunkFaces.save(done, faces);
			((SerializableChunkDataMixin) (Object) data).skindeep$faces = faces;
		}
		return data;
	}

	@ModifyReturnValue(method = "write", at = @At("RETURN"))
	private CompoundTag skindeep$save(CompoundTag data) {
		return skindeep$faces == null ? data : data.merge(skindeep$faces);
	}

	@ModifyReturnValue(method = "parse", at = @At("RETURN"))
	private static SerializableChunkData skindeep$parse(SerializableChunkData data, @Local(argsOnly = true) CompoundTag saved) {
		if (data != null) {
			((SerializableChunkDataMixin) (Object) data).skindeep$faces = saved;
		}
		return data;
	}

	@ModifyReturnValue(method = "read", at = @At("RETURN"))
	private ProtoChunk skindeep$load(ProtoChunk chunk) {
		if (chunk instanceof ImposterProtoChunk done && skindeep$faces != null) {
			ChunkFaces.load(done.getWrapped(), skindeep$faces);
		}
		return chunk;
	}
}
*///?}
