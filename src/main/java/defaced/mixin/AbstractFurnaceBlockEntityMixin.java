package defaced.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import defaced.furnace.FaceFurnace;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractFurnaceBlockEntity.class)
public class AbstractFurnaceBlockEntityMixin {
	/** Furnaces swap their block when they light up. A furnace face must not turn the wall behind it into a furnace. */
	//? if >=26.4 {
	/*@WrapWithCondition(
		method = "serverTick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlockAndUpdate(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z")
	)
	private static boolean defaced$leaveWallAlone(net.minecraft.server.level.ServerLevel level, BlockPos pos, BlockState state, @Local(argsOnly = true) AbstractFurnaceBlockEntity furnace) {
		return !(furnace instanceof FaceFurnace);
	}
	*///?} else {
	@WrapWithCondition(
		method = "serverTick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/"
			+ /*? if >=26 {*//*"server/level/ServerLevel"*//*?} else {*/"world/level/Level"/*?}*/ + ";setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z")
	)
	private static boolean defaced$leaveWallAlone(/*? if >=26 {*//*net.minecraft.server.level.ServerLevel*//*?} else {*/net.minecraft.world.level.Level/*?}*/ level, BlockPos pos, BlockState state, int flags, @Local(argsOnly = true) AbstractFurnaceBlockEntity furnace) {
		return !(furnace instanceof FaceFurnace);
	}
	//?}
}
