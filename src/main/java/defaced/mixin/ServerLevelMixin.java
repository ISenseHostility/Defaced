package defaced.mixin;

import defaced.Faces;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public class ServerLevelMixin {
	@Inject(method = /*? if >=26 {*//*"updatePOIOnBlockStateChange"*//*?} else {*/"onBlockStateChange"/*?}*/, at = @At("HEAD"))
	private void defaced$dropUnsupportedFaces(BlockPos pos, BlockState oldState, BlockState newState, CallbackInfo ci) {
		Faces.onBlockChanged((ServerLevel) (Object) this, pos, newState);
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void defaced$tickFaces(BooleanSupplier hasTime, CallbackInfo ci) {
		Faces.tick((ServerLevel) (Object) this);
	}

	@Inject(method = "close", at = @At("HEAD"))
	private void defaced$forgetFaces(CallbackInfo ci) {
		Faces.levelClosed((ServerLevel) (Object) this);
	}
}
