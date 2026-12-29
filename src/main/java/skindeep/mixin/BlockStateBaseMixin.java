package skindeep.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.FaceTnt;
import skindeep.Faces;

/** Things that happen to blocks, for the faces on them: redstone power out, and everything that sets off TNT. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateBaseMixin {
	/** The direction is the one from the block that is asking to this one, so it is asking about the opposite side. */
	@ModifyReturnValue(method = "getSignal", at = @At("RETURN"))
	private int skindeep$power(int signal, BlockGetter getter, BlockPos pos, Direction direction) {
		return signal < 15 && getter instanceof Level level && Faces.powers(level, pos, direction.getOpposite()) ? 15 : signal;
	}

	@Inject(method = /*? if >=1.21 {*/"handleNeighborChanged"/*?} else {*//*"neighborChanged"*//*?}*/, at = @At("HEAD"))
	private void skindeep$powered(CallbackInfo ci, @Local(argsOnly = true) Level level, @Local(argsOnly = true, ordinal = 0) BlockPos pos) {
		if (level instanceof ServerLevel serverLevel) {
			Faces.onNeighborChanged(serverLevel, pos);
		}
	}

	//? if >=1.21 {
	@Inject(method = "onExplosionHit", at = @At("HEAD"))
	private void skindeep$blownUp(
		CallbackInfo ci, @Local(argsOnly = true) /*? if >=26 {*//*ServerLevel*//*?} else {*/Level/*?}*/ level,
		@Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) net.minecraft.world.level.Explosion explosion
	) {
		if (level instanceof ServerLevel serverLevel && explosion.getBlockInteraction() != net.minecraft.world.level.Explosion.BlockInteraction.TRIGGER_BLOCK) {
			FaceTnt.caughtInExplosion(serverLevel, pos, explosion.getIndirectSourceEntity());
		}
	}
	//?}

	@Inject(method = "onProjectileHit", at = @At("HEAD"))
	private void skindeep$shot(Level level, BlockState state, BlockHitResult hit, Projectile projectile, CallbackInfo ci) {
		if (level instanceof ServerLevel serverLevel && projectile.isOnFire() && projectile.mayInteract(serverLevel, hit.getBlockPos())) {
			FaceTnt.light(serverLevel, hit.getBlockPos(), hit.getDirection(), projectile.getOwner() instanceof LivingEntity owner ? owner : null);
		}
	}
}
