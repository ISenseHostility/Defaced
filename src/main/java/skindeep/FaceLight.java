package skindeep;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Real light from faces. It comes from the space in front of a face rather than from the block behind it, so a jack o'lantern
 * face lights up one side of a wall and not the other. The game works out light on other threads, hence the concurrent maps.
 */
public final class FaceLight {
	/** For each space in front of a glowing face, the light from each of the six directions it could come from, four bits each. */
	private static final Map<BlockGetter, Map<Long, Integer>> LEVELS = new ConcurrentHashMap<>();

	private FaceLight() {
	}

	/** Sets how brightly this side of a block glows, as the light level of a block that would glow like it. */
	static void set(Level level, BlockPos pos, Direction side, int emission) {
		BlockPos front = pos.relative(side);
		// One less in front of the block than in the block itself.
		if (put(level, front, side, Math.max(emission - 1, 0))) {
			level.getLightEngine().checkBlock(front);
		}
	}

	/** For a block that is being unloaded. Its light stays in the world, and is saved with it. */
	static void forget(Level level, BlockPos pos) {
		for (Direction side : Direction.values()) {
			put(level, pos.relative(side), side, 0);
		}
	}

	static void forget(Level level) {
		LEVELS.remove(level);
	}

	/** Returns whether that changed anything. */
	private static boolean put(Level level, BlockPos front, Direction side, int light) {
		Map<Long, Integer> lights = LEVELS.get(level);
		if (lights == null) {
			if (light == 0) {
				return false;
			}
			lights = LEVELS.computeIfAbsent(level, l -> new ConcurrentHashMap<>());
		}
		int shift = side.get3DDataValue() * 4;
		int before = lights.getOrDefault(front.asLong(), 0);
		int after = before & ~(15 << shift) | light << shift;
		if (after == 0) {
			lights.remove(front.asLong());
		} else {
			lights.put(front.asLong(), after);
		}
		return after != before;
	}

	/** The light that faces give off into this space, which is none if there is a solid block in it. */
	public static int in(BlockGetter level, long pos, BlockState state) {
		Map<Long, Integer> lights = LEVELS.get(level);
		Integer sides = lights == null ? null : lights.get(pos);
		if (sides == null || state.isSolidRender(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)) {
			return 0;
		}
		int brightest = 0;
		for (int left = sides; left != 0; left >>>= 4) {
			brightest = Math.max(brightest, left & 15);
		}
		return brightest;
	}
}
