package defaced;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What is left when a block loses its face. It does nothing and drops nothing until it gets that face back. */
public class BlankBlock extends BaseEntityBlock {
	public BlankBlock(Properties properties) {
		super(properties);
	}

	//? if >=1.21 && <26.4 {
	public static final com.mojang.serialization.MapCodec<BlankBlock> CODEC = simpleCodec(BlankBlock::new);

	@Override
	protected com.mojang.serialization.MapCodec<BlankBlock> codec() {
		return CODEC;
	}
	//?}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new BlankBlockEntity(pos, state);
	}

	@Override
	public RenderShape getRenderShape(BlockState state) {
		return RenderShape.MODEL;
	}

	//? if <26 {
	@Override
	public void onRemove(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BlankBlockEntity blank) {
			blank.spill(level);
		}
		super.onRemove(state, level, pos, newState, movedByPiston);
	}
	//?}
}
