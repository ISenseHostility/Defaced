package defaced;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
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
			Compat.load(restored, inside, level);
			restored.setChanged();
		}
		return true;
	}

	void spill(Level level) {
		NonNullList<ItemStack> items = NonNullList.withSize(MOST_SLOTS, ItemStack.EMPTY);
		Compat.loadItems(contents, items, level);
		Containers.dropContents(level, worldPosition, items);
	}

	private void load(CompoundTag was, CompoundTag contents, int version) {
		original = NbtUtils.readBlockState(/*? if >=26 {*//*BuiltInRegistries.BLOCK*//*?} else {*/BuiltInRegistries.BLOCK.asLookup()/*?}*/, Compat.upgradeState(was, version));
		this.contents = Compat.upgradeContents(contents, BuiltInRegistries.BLOCK.getKey(original.getBlock()).toString(), version);
	}

	//? if >=26 {
	/*@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level != null) {
			spill(level);
		}
	}

	@Override
	protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
		super.saveAdditional(output);
		output.store("original", CompoundTag.CODEC, NbtUtils.writeBlockState(original));
		output.store("contents", CompoundTag.CODEC, contents);
		output.putInt("data_version", Compat.dataVersion());
	}

	@Override
	protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
		super.loadAdditional(input);
		load(input.read("original", CompoundTag.CODEC).orElseGet(CompoundTag::new), input.read("contents", CompoundTag.CODEC).orElseGet(CompoundTag::new),
			input.getIntOr("data_version", 0));
	}
	*///?} else {
	@Override
	protected void saveAdditional(CompoundTag tag/*? if >=1.21 {*/, net.minecraft.core.HolderLookup.Provider registries/*?}*/) {
		super.saveAdditional(tag/*? if >=1.21 {*/, registries/*?}*/);
		tag.put("original", NbtUtils.writeBlockState(original));
		tag.put("contents", contents);
		tag.putInt("data_version", Compat.dataVersion());
	}

	@Override
	//? if >=1.21 {
	protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
	//?} else {
	/*public void load(CompoundTag tag) {
		super.load(tag);
	*///?}
		load(tag.getCompound("original"), tag.getCompound("contents"), tag.getInt("data_version"));
	}
	//?}
}
