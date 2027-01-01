package defaced.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import defaced.FaceHoppers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Comparators that read how full a furnace or barrel face is, straight from its block or through the block in between. */
@Mixin(ComparatorBlock.class)
public class ComparatorBlockMixin {
	@ModifyReturnValue(method = "getInputSignal", at = @At("RETURN"))
	private int defaced$readFace(int signal, Level level, BlockPos pos, BlockState state) {
		Direction way = state.getValue(HorizontalDirectionalBlock.FACING);
		BlockPos at = pos.relative(way);
		// A block that says something itself, like a copper bulb, comes before what is stuck to it.
		if (level.getBlockState(at).hasAnalogOutputSignal()) {
			return signal;
		}
		int face = FaceHoppers.fullness(level, at, way.getOpposite());
		if (face >= 0) {
			return face;
		}
		BlockPos behind = at.relative(way);
		if (signal >= 15 || !level.getBlockState(at).isRedstoneConductor(level, at) || level.getBlockState(behind).hasAnalogOutputSignal()) {
			return signal;
		}
		face = FaceHoppers.fullness(level, behind, way.getOpposite());
		return face >= 0 ? face : signal;
	}
}
