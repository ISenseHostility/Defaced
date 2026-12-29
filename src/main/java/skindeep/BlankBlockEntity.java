package skindeep;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers which block a blank one used to be, and anything that was inside it. */
public class BlankBlockEntity extends BlockEntity {
	private static final int MOST_SLOTS = 27;

	private BlockState original = Blocks.AIR.defaultBlockState();
	private CompoundTag contents = new CompoundTag();

	public BlankBlockEntity(BlockPos pos, BlockState state) {
		super(ModContent.BLANK_BLOCK_ENTITY, pos, state);
	}

	void remember(BlockState original, CompoundTag contents) {
		this.original = original;
		this.contents = contents;
		setChanged();
	}

	/** Turns back into the original block if this is the face it lost. */
	boolean restore(Level level, FaceType face) {
		if (FaceType.from(original) != face) {
			return false;
		}
		CompoundTag inside = contents;
		contents = new CompoundTag();
		level.setBlock(worldPosition, original, Block.UPDATE_ALL);
		BlockEntity restored = level.getBlockEntity(worldPosition);
		if (restored != null) {
			restored.loadWithComponents(inside, level.registryAccess());
			restored.setChanged();
		}
		return true;
	}

	void spill(Level level) {
		NonNullList<ItemStack> items = NonNullList.withSize(MOST_SLOTS, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(contents, items, level.registryAccess());
		Containers.dropContents(level, worldPosition, items);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.put("original", NbtUtils.writeBlockState(original));
		tag.put("contents", contents);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		original = NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), tag.getCompound("original"));
		contents = tag.getCompound("contents");
	}
}
