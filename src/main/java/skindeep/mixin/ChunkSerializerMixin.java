//? if <26 {
package skindeep.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skindeep.ChunkFaces;

/** Saves faces with their chunk. */
@Mixin(ChunkSerializer.class)
public class ChunkSerializerMixin {
	@ModifyReturnValue(method = "write", at = @At("RETURN"))
	private static CompoundTag skindeep$save(CompoundTag data, @Local(argsOnly = true) ChunkAccess chunk) {
		if (chunk instanceof LevelChunk done) {
			ChunkFaces.save(done, data);
		}
		return data;
	}

	@ModifyReturnValue(method = "read", at = @At("RETURN"))
	private static ProtoChunk skindeep$load(ProtoChunk chunk, @Local(argsOnly = true) CompoundTag data) {
		if (chunk instanceof ImposterProtoChunk done) {
			ChunkFaces.load(done.getWrapped(), data);
		}
		return chunk;
	}
}
//?}
