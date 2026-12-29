//? if >=26 {
/*package defaced.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import defaced.ChunkFaces;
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

/^*
 * Saves faces with their chunk. The game takes a snapshot of the chunk, which it writes to disk on another thread later on,
 * so the faces have to be in that snapshot.
 ^/
@Mixin(SerializableChunkData.class)
public class SerializableChunkDataMixin {
	@Unique
	@Nullable
	private CompoundTag defaced$faces;

	@ModifyReturnValue(method = "copyOf", at = @At("RETURN"))
	private static SerializableChunkData defaced$snapshot(SerializableChunkData data, @Local(argsOnly = true) ChunkAccess chunk) {
		if (chunk instanceof LevelChunk done) {
			CompoundTag faces = new CompoundTag();
			ChunkFaces.save(done, faces);
			((SerializableChunkDataMixin) (Object) data).defaced$faces = faces;
		}
		return data;
	}

	@ModifyReturnValue(method = "write", at = @At("RETURN"))
	private CompoundTag defaced$save(CompoundTag data) {
		return defaced$faces == null ? data : data.merge(defaced$faces);
	}

	@ModifyReturnValue(method = "parse", at = @At("RETURN"))
	private static SerializableChunkData defaced$parse(SerializableChunkData data, @Local(argsOnly = true) CompoundTag saved) {
		if (data != null) {
			((SerializableChunkDataMixin) (Object) data).defaced$faces = saved;
		}
		return data;
	}

	@ModifyReturnValue(method = "read", at = @At("RETURN"))
	private ProtoChunk defaced$load(ProtoChunk chunk) {
		if (chunk instanceof ImposterProtoChunk done && defaced$faces != null) {
			ChunkFaces.load(done.getWrapped(), defaced$faces);
		}
		return chunk;
	}
}
*///?}
