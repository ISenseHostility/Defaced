//? if <1.21 {
/*package skindeep.mixin;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.FaceTnt;

/^* In newer versions every block is told about an explosion that reaches it. See BlockStateBaseMixin. ^/
@Mixin(Explosion.class)
public abstract class ExplosionMixin {
	@Shadow
	@Final
	private Level level;

	@Inject(method = "finalizeExplosion", at = @At("HEAD"))
	private void skindeep$setOffTnt(boolean particles, CallbackInfo ci) {
		Explosion explosion = (Explosion) (Object) this;
		if (level instanceof ServerLevel serverLevel && explosion.interactsWithBlocks()) {
			for (BlockPos pos : List.copyOf(explosion.getToBlow())) {
				FaceTnt.caughtInExplosion(serverLevel, pos, explosion.getIndirectSourceEntity());
			}
		}
	}
}
*///?}
