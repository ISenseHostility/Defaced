package defaced.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import defaced.FaceHoppers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Droppers that fill furnace and barrel faces. See {@link FaceHoppers}. */
//? if >=26.4 {
/*@Mixin(net.minecraft.core.dispenser.InsertIntoContainerDispenseBehavior.class)
*///?} else {
@Mixin(net.minecraft.world.level.block.DropperBlock.class)
//?}
public class DropperBlockMixin {
	//? if >=26.4 {
	/*@Inject(method = "execute", at = @At("HEAD"), cancellable = true)
	private void defaced$fillFace(
		net.minecraft.core.dispenser.BlockSource source, ItemStack stack, CallbackInfoReturnable<net.minecraft.core.dispenser.DispenseBehavior.DispenseResult> cir
	) {
		ItemStack left = FaceHoppers.insert(source.level(), source.pos(), source.state().getValue(DispenserBlock.FACING), source.blockEntity(), stack.copyWithCount(1));
		if (left != null) {
			cir.setReturnValue(left.isEmpty()
				? net.minecraft.core.dispenser.DispenseBehavior.DispenseResult.success(stack.copyWithCount(stack.getCount() - 1))
				: net.minecraft.core.dispenser.DispenseBehavior.DispenseResult.stoppingFailure());
		}
	}
	*///?} else {
	@Inject(method = "dispenseFrom", at = @At("HEAD"), cancellable = true)
	private void defaced$fillFace(CallbackInfo ci, @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos) {
		if (!(level.getBlockEntity(pos) instanceof DispenserBlockEntity dropper)) {
			return;
		}
		int slot = dropper.getRandomSlot(level.getRandom());
		if (slot < 0) {
			return;
		}
		ItemStack one = dropper.getItem(slot).copyWithCount(1);
		ItemStack left = FaceHoppers.insert(level, pos, level.getBlockState(pos).getValue(DispenserBlock.FACING), dropper, one);
		if (left != null) {
			if (left.isEmpty()) {
				dropper.removeItem(slot, 1);
			}
			ci.cancel();
		}
	}
	//?}
}
