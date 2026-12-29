package defaced.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import defaced.OldName;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** For players, and everything about a world that isn't in its chunks. */
@Mixin(NbtIo.class)
public class NbtIoMixin {
	@ModifyReturnValue(
		//? if >=1.21 {
		method = "readCompressed(Ljava/io/InputStream;Lnet/minecraft/nbt/NbtAccounter;)Lnet/minecraft/nbt/CompoundTag;",
		//?} else {
		/*method = "readCompressed(Ljava/io/InputStream;)Lnet/minecraft/nbt/CompoundTag;",
		*///?}
		at = @At("RETURN")
	)
	private static CompoundTag defaced$replaceOldName(CompoundTag tag) {
		return OldName.replaceIn(tag);
	}
}
