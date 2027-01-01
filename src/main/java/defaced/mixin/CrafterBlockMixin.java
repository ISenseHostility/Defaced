//? if >=1.21 {
package defaced.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import defaced.FaceHoppers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Crafters that put what they make into furnace and barrel faces. See {@link FaceHoppers}. */
@Mixin(CrafterBlock.class)
public class CrafterBlockMixin {
	/** Anything that doesn't fit is left to the game, which throws it out in front. */
	@Inject(method = "dispenseItem", at = @At("HEAD"), cancellable = true)
	private void defaced$fillFace(
		CallbackInfo ci, @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) CrafterBlockEntity crafter,
		@Local(argsOnly = true) LocalRef<ItemStack> made, @Local(argsOnly = true) BlockState state
	) {
		ItemStack left = FaceHoppers.insert(level, pos, state.getValue(BlockStateProperties.ORIENTATION).front(), crafter, made.get());
		if (left != null) {
			made.set(left);
			if (left.isEmpty()) {
				ci.cancel();
			}
		}
	}
}
//?}
