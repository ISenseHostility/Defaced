package skindeep.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import skindeep.furnace.FaceFurnace;

@Mixin(AbstractFurnaceBlockEntity.class)
public class AbstractFurnaceBlockEntityMixin {
	/** Furnaces swap their block when they light up. A furnace face must not turn the wall behind it into a furnace. */
	@WrapWithCondition(
		method = "serverTick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/"
			+ /*? if >=26 {*//*"server/level/ServerLevel"*//*?} else {*/"world/level/Level"/*?}*/ + ";setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z")
	)
	private static boolean skindeep$leaveWallAlone(/*? if >=26 {*//*net.minecraft.server.level.ServerLevel*//*?} else {*/net.minecraft.world.level.Level/*?}*/ level, BlockPos pos, BlockState state, int flags, @Local(argsOnly = true) AbstractFurnaceBlockEntity furnace) {
		return !(furnace instanceof FaceFurnace);
	}
}
