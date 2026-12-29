package skindeep;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What is left when a block loses its face. It does nothing and drops nothing until it gets that face back. */
public class BlankBlock extends BaseEntityBlock {
	public static final MapCodec<BlankBlock> CODEC = simpleCodec(BlankBlock::new);

	public BlankBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<BlankBlock> codec() {
		return CODEC;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new BlankBlockEntity(pos, state);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BlankBlockEntity blank) {
			blank.spill(level);
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}
}
