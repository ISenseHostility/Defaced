package defaced.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import defaced.FaceHoppers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hoppers that work with furnace and barrel faces. See {@link FaceHoppers}. */
@Mixin(HopperBlockEntity.class)
public class HopperBlockEntityMixin {
	// Forge gave this one other parameters in 1.20.1, so it isn't scrambled there like the rest of the game.
	@Inject(method = "ejectItems", at = @At("HEAD"), cancellable = true/*? if forge && <1.21 {*//*, remap = false*//*?}*/)
	private static void defaced$fillFace(CallbackInfoReturnable<Boolean> cir, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
		Boolean moved = FaceHoppers.push(level, pos);
		if (moved != null) {
			cir.setReturnValue(moved);
		}
	}

	@Inject(method = "suckInItems", at = @At("HEAD"), cancellable = true)
	private static void defaced$emptyFace(Level level, Hopper hopper, CallbackInfoReturnable<Boolean> cir) {
		Boolean moved = FaceHoppers.pull(level, hopper);
		if (moved != null) {
			cir.setReturnValue(moved);
		}
	}
}
