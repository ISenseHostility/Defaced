package skindeep.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skindeep.Faces;
import skindeep.MobFaces;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	/** Sliding on ice faces, for players and mobs. See {@link EntityMixin}. */
	@WrapOperation(
		method = "travel",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
	)
	private BlockState skindeep$standOnFace(Level level, BlockPos pos, Operation<BlockState> original) {
		return Faces.floor(level, pos, original.call(level, pos));
	}

	/** Stops fooled mobs from picking someone as a target. */
	@ModifyReturnValue(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("RETURN"))
	private boolean skindeep$cannotSee(boolean canAttack, LivingEntity target) {
		return canAttack && !MobFaces.cannotSee((LivingEntity) (Object) this, target);
	}
}
