//? if fabric && >=26 {
/*package defaced.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import defaced.ClientFaces;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/^*
 * Fabric API's own renderer. For smooth lighting it takes the light from inside a block whose neighbour is solid, which is
 * none at all, so whatever is behind a window would be black. It is not essential, so it is left out if this ever changes.
 ^/
@Pseudo
@Mixin(targets = "net.fabricmc.fabric.impl.client.indigo.renderer.aocalc.AoCalculator", remap = false)
public class AoCalculatorMixin {
	@Shadow
	@Final
	private BlockPos.MutableBlockPos searchPos;

	@WrapOperation(method = "computeFace*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isSolidRender()Z"), require = 0)
	private boolean defaced$lightWindows(BlockState neighbour, Operation<Boolean> original) {
		return original.call(neighbour) && ClientFaces.windowSide(searchPos) == null;
	}

	//? if >=26.4 {
	/^* It also leaves out the light of blocks that light can't get through. ^/
	@WrapOperation(method = "computeFace*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;isLightPermeable()Z"), require = 0)
	private boolean defaced$lightGoesThroughWindows(BlockState neighbour, Operation<Boolean> original) {
		return original.call(neighbour) || ClientFaces.windowSide(searchPos) != null;
	}
	//?}
}
*///?}
