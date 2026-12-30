package defaced.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import defaced.Faces;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Wherever vanilla asks "which block is this entity standing on?", the answer is the face stuck to its top.
 * Vanilla's own slime, ice and magma code then does the rest. This one covers landing, bouncing, burning, footsteps and
 * wading through honey.
 */
@Mixin(Entity.class)
public class EntityMixin {
	@WrapOperation(
		method = {"move", "spawnSprintParticle", "getBlockSpeedFactor", "getBlockJumpFactor"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
	)
	private BlockState defaced$standOnFace(Level level, BlockPos pos, Operation<BlockState> original) {
		return Faces.floor(level, pos, original.call(level, pos));
	}

	//? if >=26 {
	/*/^* Fall damage for players, who don't get it from moving. In older versions this is in ServerPlayer. ^/
	@WrapOperation(
		//? if >=26.4 {
		method = "updateFallDistanceAndCheckFallDamageForClientControlledEntity",
		//?} else {
		method = "doCheckFallDamage",
		//?}
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
	)
	private BlockState defaced$landOnFace(Level level, BlockPos pos, Operation<BlockState> original) {
		return Faces.floor(level, pos, original.call(level, pos));
	}

	/^* Burning. In older versions that is part of moving. ^/
	@WrapOperation(
		//? if >=26.4 {
		method = "applyEffectsFromBlocks(Ljava/util/List;Z)V",
		//?} else {
		method = "applyEffectsFromBlocks(Ljava/util/List;)V",
		//?}
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;", ordinal = 0)
	)
	private BlockState defaced$stepOnFace(Level level, BlockPos pos, Operation<BlockState> original) {
		return Faces.floor(level, pos, original.call(level, pos));
	}
	*///?}
}
