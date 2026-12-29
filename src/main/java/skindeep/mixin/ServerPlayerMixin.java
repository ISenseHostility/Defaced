package skindeep.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.FaceOwner;
import skindeep.Faces;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
	//? if <26 {
	/** Players get their fall damage from here rather than from moving. See {@link EntityMixin}. */
	@WrapOperation(
		method = "doCheckFallDamage",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
	)
	private BlockState skindeep$standOnFace(Level level, BlockPos pos, Operation<BlockState> original) {
		return Faces.floor(level, pos, original.call(level, pos));
	}
	//?}

	/** Coming back from the End makes a new player too, but nobody has died. Only dying gives you a new face. */
	@Inject(method = "restoreFrom", at = @At("TAIL"))
	private void skindeep$keepLoss(ServerPlayer old, boolean alive, CallbackInfo ci) {
		if (alive) {
			((FaceOwner) this).skindeep$set(null, ((FaceOwner) old).skindeep$isFaceless());
		}
	}
}
