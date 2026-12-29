package defaced.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import defaced.OldName;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.storage.RegionFileStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** For chunks, and the mobs in them. */
@Mixin(RegionFileStorage.class)
public class RegionFileStorageMixin {
	@ModifyReturnValue(method = "read", at = @At("RETURN"))
	private CompoundTag defaced$replaceOldName(CompoundTag tag) {
		return OldName.replaceIn(tag);
	}
}
