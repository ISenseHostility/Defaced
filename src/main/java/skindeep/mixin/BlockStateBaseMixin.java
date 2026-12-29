package skindeep.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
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

	@Inject(method = "handleNeighborChanged", at = @At("HEAD"))
	private void skindeep$powered(Level level, BlockPos pos, Block source, BlockPos from, boolean moved, CallbackInfo ci) {
		if (level instanceof ServerLevel serverLevel) {
			Faces.onNeighborChanged(serverLevel, pos);
		}
	}

	@Inject(method = "onExplosionHit", at = @At("HEAD"))
	private void skindeep$blownUp(Level level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> drops, CallbackInfo ci) {
		if (level instanceof ServerLevel serverLevel && explosion.getBlockInteraction() != Explosion.BlockInteraction.TRIGGER_BLOCK) {
			FaceTnt.caughtInExplosion(serverLevel, pos, explosion.getIndirectSourceEntity());
		}
	}

	@Inject(method = "onProjectileHit", at = @At("HEAD"))
	private void skindeep$shot(Level level, BlockState state, BlockHitResult hit, Projectile projectile, CallbackInfo ci) {
		if (level instanceof ServerLevel serverLevel && projectile.isOnFire() && projectile.mayInteract(level, hit.getBlockPos())) {
			FaceTnt.light(serverLevel, hit.getBlockPos(), hit.getDirection(), projectile.getOwner() instanceof LivingEntity owner ? owner : null);
		}
	}
}
