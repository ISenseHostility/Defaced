package skindeep.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skindeep.Faces;

/** Sliding on ice faces, for dropped items. See {@link EntityMixin}. */
@Mixin(ItemEntity.class)
public class ItemEntityMixin {
	@WrapOperation(
		method = "tick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
	)
	private BlockState skindeep$standOnFace(Level level, BlockPos pos, Operation<BlockState> original) {
		return Faces.floor(level, pos, original.call(level, pos));
	}
}
