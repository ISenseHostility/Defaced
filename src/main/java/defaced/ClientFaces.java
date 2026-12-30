package defaced;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The client's copy of the faces around the player. Player movement is worked out on the client, so slime and ice
 * need this as much as rendering does. Chunk meshes are built on worker threads, hence the concurrent map.
 */
public final class ClientFaces {
	private static final Map<BlockPos, List<FaceSync.Side>> FACES = new ConcurrentHashMap<>();
	/**
	 * Which cubes of 16 blocks may have faces in them, so that drawing all the others costs next to nothing. Several cubes
	 * can share an entry, and entries stay when faces go: a wrong yes only costs a lookup, and there is never a wrong no.
	 */
	private static final boolean[] MAYBE = new boolean[4096];
	@Nullable
	private static volatile Level level;

	private ClientFaces() {
	}

	/** Called on the client's main thread. Returns whether the light around the block has changed. */
	public static boolean accept(Level current, FaceSync.BlockFaces block) {
		if (level != current) {
			clear();
			level = current;
		}
		if (block.sides().isEmpty()) {
			FACES.remove(block.pos());
		} else {
			MAYBE[cube(block.pos().getX(), block.pos().getY(), block.pos().getZ())] = true;
			FACES.put(block.pos().immutable(), List.copyOf(block.sides()));
		}
		boolean light = false;
		for (Direction side : Direction.values()) {
			int emission = 0;
			for (FaceSync.Side face : block.sides()) {
				if (face.side() == side) {
					emission = face.type().sourceState(face.active()).getLightEmission();
				}
			}
			light |= FaceLight.set(current, block.pos(), side, emission);
		}
		return light;
	}

	/** A quick check that rules out nearly everything: false means that neither this block nor the one next to it has a face. */
	public static boolean maybeAt(BlockPos pos, Direction side) {
		return MAYBE[cube(pos.getX(), pos.getY(), pos.getZ())]
			|| MAYBE[cube(pos.getX() + side.getStepX(), pos.getY() + side.getStepY(), pos.getZ() + side.getStepZ())];
	}

	/** The same for all sides of this block at once. */
	public static boolean maybeAround(BlockPos pos) {
		for (Direction side : Direction.values()) {
			if (maybeAt(pos, side)) {
				return true;
			}
		}
		return false;
	}

	public static List<FaceSync.Side> at(BlockPos pos) {
		return MAYBE[cube(pos.getX(), pos.getY(), pos.getZ())] ? FACES.getOrDefault(pos, List.of()) : List.of();
	}

	private static int cube(int x, int y, int z) {
		return (x >> 4 & 15) << 8 | (y >> 4 & 15) << 4 | z >> 4 & 15;
	}

	@Nullable
	public static FaceType get(Level from, BlockPos pos, Direction side) {
		return from == level ? get(pos, side) : null;
	}

	@Nullable
	public static FaceType get(BlockPos pos, Direction side) {
		for (FaceSync.Side face : at(pos)) {
			if (face.side() == side) {
				return face.type();
			}
		}
		return null;
	}

	/** The first side of this block with a glass face on it, or null if you can't see into it. */
	@Nullable
	public static Direction windowSide(BlockPos pos) {
		for (FaceSync.Side face : at(pos)) {
			if (face.type() == FaceType.GLASS) {
				return face.side();
			}
		}
		return null;
	}

	public static void forgetChunk(Level from, ChunkPos chunk) {
		if (from == level) {
			FACES.keySet().removeIf(pos -> {
				boolean gone = chunk.equals(Compat.chunkAt(pos));
				if (gone) {
					FaceLight.forget(from, pos);
				}
				return gone;
			});
		}
	}

	public static void clear() {
		FACES.clear();
		Arrays.fill(MAYBE, false);
		if (level != null) {
			FaceLight.forget(level);
		}
		level = null;
	}
}
