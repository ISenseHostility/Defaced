package defaced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import defaced.Faces;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Boats that slide on ice faces. They look at the floor in a way of their own. See {@link EntityMixin}. */
@Mixin(net.minecraft.world.entity.vehicle.Boat.class)
public class BoatMixin {
	@WrapOperation(
		method = "getGroundFriction",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
	)
	private BlockState defaced$slideOnFace(Level level, BlockPos pos, Operation<BlockState> original) {
		return Faces.floor(level, pos, original.call(level, pos));
	}
}
