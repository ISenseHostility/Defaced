package defaced;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.Hopper;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Hoppers, droppers, crafters and comparators next to a block with a furnace or barrel face on it. They treat the block as if it
 * were that furnace or barrel. The game, the loaders and other mods each have their own way to look up what is next to a block,
 * so this is asked before any of them.
 */
public final class FaceHoppers {
	private FaceHoppers() {
	}

	/** Moves one item from a hopper into what it points at. Returns whether that worked, or null if there is no such face. */
	@Nullable
	public static Boolean push(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!state.hasProperty(HopperBlock.FACING)) {
			return null;
		}
		Direction way = state.getValue(HopperBlock.FACING), side = way.getOpposite();
		List<Container> faces = touching(level, pos.relative(way), side);
		if (faces.isEmpty() || !(level.getBlockEntity(pos) instanceof HopperBlockEntity hopper)) {
			return null;
		}
		for (Container face : faces) {
			for (int slot = 0; slot < hopper.getContainerSize(); slot++) {
				if (move(hopper, slot, face, side)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Moves one item into a hopper, or a minecart with one, from the block above it. Returns the same as {@link #push}. */
	@Nullable
	public static Boolean pull(Level level, Hopper hopper) {
		List<Container> faces = touching(level, BlockPos.containing(hopper.getLevelX(), hopper.getLevelY() + 1, hopper.getLevelZ()), Direction.DOWN);
		if (faces.isEmpty()) {
			return null;
		}
		for (Container face : faces) {
			int[] slots = face instanceof WorldlyContainer sided ? sided.getSlotsForFace(Direction.DOWN) : IntStream.range(0, face.getContainerSize()).toArray();
			for (int slot : slots) {
				boolean allowed = !(face instanceof WorldlyContainer sided) || sided.canTakeItemThroughFace(slot, face.getItem(slot), Direction.DOWN);
				if (allowed && move(face, slot, hopper, null)) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * Puts something from a dropper or crafter into what it points at. Returns what didn't fit, or null if there is no such face.
	 */
	@Nullable
	public static ItemStack insert(Level level, BlockPos pos, Direction way, Container from, ItemStack stack) {
		Direction side = way.getOpposite();
		List<Container> faces = touching(level, pos.relative(way), side);
		if (faces.isEmpty()) {
			return null;
		}
		ItemStack left = stack.copy();
		for (Container face : faces) {
			if (!left.isEmpty()) {
				left = HopperBlockEntity.addItem(from, face, left, side);
			}
		}
		return left;
	}

	/** How full the faces are that a comparator can read, like {@link #touching}, or -1 if there are none. The fullest one counts. */
	public static int fullness(Level level, BlockPos pos, Direction side) {
		int most = -1;
		for (Container face : touching(level, pos, side)) {
			most = Math.max(most, AbstractContainerMenu.getRedstoneSignalFromContainer(face));
		}
		return most;
	}

	private static boolean move(Container from, int slot, Container to, @Nullable Direction side) {
		ItemStack before = from.getItem(slot);
		if (before.isEmpty()) {
			return false;
		}
		before = before.copy();
		if (HopperBlockEntity.addItem(from, to, from.removeItem(slot, 1), side).isEmpty()) {
			from.setChanged();
			to.setChanged();
			return true;
		}
		from.setItem(slot, before);
		return false;
	}

	/** What is behind the face on this side of a block or, if there is nothing there, behind those on its other sides. */
	private static List<Container> touching(Level level, BlockPos pos, Direction side) {
		var faces = Faces.on(level, pos);
		if (faces.isEmpty()) {
			return List.of();
		}
		// A real barrel, or a block from another mod that holds things, comes before what is stuck to it.
		BlockState state = level.getBlockState(pos);
		if (state.hasBlockEntity() && !state.is(ModContent.BLANK_BLOCK)) {
			return List.of();
		}
		StuckFace touched = faces.get(side);
		if (touched != null && touched.container() instanceof Container container) {
			return List.of(container);
		}
		List<Container> others = new ArrayList<>();
		for (StuckFace face : faces.values()) {
			if (face.container() instanceof Container container) {
				others.add(container);
			}
		}
		return others;
	}
}
