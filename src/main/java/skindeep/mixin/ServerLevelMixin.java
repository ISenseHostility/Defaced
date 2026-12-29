package skindeep.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.Faces;

@Mixin(ServerLevel.class)
public class ServerLevelMixin {
	@Inject(method = "onBlockStateChange", at = @At("HEAD"))
	private void skindeep$dropUnsupportedFaces(BlockPos pos, BlockState oldState, BlockState newState, CallbackInfo ci) {
		Faces.onBlockChanged((ServerLevel) (Object) this, pos, newState);
	}
}
