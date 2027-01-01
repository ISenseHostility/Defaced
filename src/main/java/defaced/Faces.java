package defaced;

import defaced.furnace.FaceFurnace;
import defaced.loader.Loader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/** The one rule of the mod: peel a face off, stick it on, and it keeps working. */
public final class Faces {
	/** Furnace faces that are loaded and need ticking. */
	private static final Map<ServerLevel, Set<FaceFurnace>> FURNACES = new HashMap<>();

	private Faces() {
	}

	// ---- Looking faces up ----

	@Nullable
	public static FaceType get(Level level, BlockPos pos, Direction side) {
		if (level.isClientSide()) {
			return ClientFaces.get(level, pos, side);
		}
		StuckFace face = getStuck(level, pos, side);
		return face == null ? null : face.type();
	}

	@Nullable
	public static StuckFace getStuck(Level level, BlockPos pos, Direction side) {
		return on(level, pos).get(side);
	}

	/** Every face stuck to this block, on the server. Do not modify. */
	static Map<Direction, StuckFace> on(Level level, BlockPos pos) {
		ChunkFaces faces = inChunk(level, pos);
		return faces == null ? Map.of() : faces.at(pos);
	}

	/** What an entity standing on this block is really standing on: the face stuck to its top, if there is one. */
	public static BlockState floor(Level level, BlockPos pos, BlockState actual) {
		FaceType face = get(level, pos, Direction.UP);
		return face == null ? actual : face.sourceState();
	}

	/**
	 * Only ever looks at chunks that are already there. Terrain generation reports its block changes from other threads
	 * while the server waits for it, so asking the server for a chunk at that point would freeze the game.
	 */
	@Nullable
	private static ChunkFaces inChunk(Level level, BlockPos pos) {
		LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
		return chunk == null ? null : ChunkFaces.of(chunk);
	}

	// ---- Peeling and sticking ----

	/** Peels whatever is on this side: a face someone stuck there, or else the block's own. Null if neither. */
	@Nullable
	public static FaceType peel(ServerLevel level, BlockPos pos, Direction side) {
		StuckFace stuck = remove(level, pos, side);
		if (stuck != null) {
			play(level, pos, Compat.PEEL_SOUND);
			return stuck.type();
		}

		BlockState state = level.getBlockState(pos);
		FaceType type = FaceType.on(state, side);
		if (type == null) {
			return null;
		}
		BlockEntity blockEntity = level.getBlockEntity(pos);
		if (blockEntity instanceof RandomizableContainerBlockEntity container) {
			// Barrels in villages and wrecks are only filled when someone first opens them.
			container.unpackLootTable(null);
		}
		CompoundTag contents = blockEntity == null ? new CompoundTag() : blockEntity.saveWithoutMetadata(/*? if >=1.21 {*/level.registryAccess()/*?}*/);
		// Taken away first so that it doesn't spill its contents: the blank block looks after them.
		level.removeBlockEntity(pos);
		level.setBlock(pos, ModContent.BLANK_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof BlankBlockEntity blank) {
			blank.remember(state, contents);
		}
		play(level, pos, Compat.PEEL_SOUND);
		return type;
	}

	/** Sticks a face on this side. A blank block that is given its own face back turns into itself again. */
	public static boolean stick(ServerLevel level, BlockPos pos, Direction side, FaceType type) {
		if (level.getBlockEntity(pos) instanceof BlankBlockEntity blank && blank.restore(level, type)) {
			play(level, pos, Compat.STICK_SOUND);
			return true;
		}
		if (getStuck(level, pos, side) != null || !canHoldFace(level, pos, level.getBlockState(pos))) {
			return false;
		}
		LevelChunk chunk = level.getChunkAt(pos);
		ChunkFaces faces = ChunkFaces.of(chunk);
		if (faces == null) {
			faces = new ChunkFaces();
			((ChunkFaces.Owner) chunk).defaced$setFaces(faces);
		}
		StuckFace face = new StuckFace(type);
		faces.put(pos, side, face);
		start(level, pos, side, face);
		changed(level, pos);
		play(level, pos, Compat.STICK_SOUND);
		powerChanged(level, pos, side, type);
		if (face.container() != null) {
			contentsChanged(level, pos);
			// Mods like Lithium let a hopper sleep until something next to it changes, as it does when a real barrel is placed.
			level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
		}
		FaceTnt.lightIfPowered(level, pos);
		return true;
	}

	/** A redstone face powers whatever is in front of it, and nothing else. */
	public static boolean powers(Level level, BlockPos pos, Direction side) {
		return get(level, pos, side) == FaceType.REDSTONE;
	}

	private static void powerChanged(ServerLevel level, BlockPos pos, Direction side, FaceType type) {
		if (type == FaceType.REDSTONE) {
			level.neighborChanged(pos.relative(side), level.getBlockState(pos).getBlock(), /*? if >=26 {*//*null*//*?} else {*/pos/*?}*/);
		}
	}

	/** Has comparators look at this block again. Furnaces do this by themselves. */
	static void contentsChanged(ServerLevel level, BlockPos pos) {
		level.updateNeighbourForOutputSignal(pos, level.getBlockState(pos).getBlock());
	}

	/** Faces only stick to full cubes. */
	private static boolean canHoldFace(Level level, BlockPos pos, BlockState state) {
		return Block.isShapeFullBlock(state.getCollisionShape(level, pos)) && Block.isShapeFullBlock(state.getShape(level, pos));
	}

	/** Called whenever a block changes. Faces fall off, as items, if their block can't hold them any more. */
	public static void onBlockChanged(ServerLevel level, BlockPos pos, BlockState newState) {
		ChunkFaces faces = inChunk(level, pos);
		if (faces == null || faces.at(pos).isEmpty() || canHoldFace(level, pos, newState)) {
			return;
		}
		for (Direction side : List.copyOf(faces.at(pos).keySet())) {
			StuckFace face = remove(level, pos, side);
			Block.popResource(level, pos, ModContent.looseFace(face.type()));
		}
	}

	/** Called whenever something next to a block changes, which is how redstone tells a block that it is powered. */
	public static void onNeighborChanged(ServerLevel level, BlockPos pos) {
		if (!on(level, pos).isEmpty()) {
			FaceTnt.lightIfPowered(level, pos);
		}
	}

	/** Takes a face away for good, along with anything it was doing. What was inside drops. */
	@Nullable
	static StuckFace remove(ServerLevel level, BlockPos pos, Direction side) {
		LevelChunk chunk = level.getChunkAt(pos);
		ChunkFaces faces = ChunkFaces.of(chunk);
		StuckFace removed = faces == null ? null : faces.remove(pos, side);
		if (removed != null) {
			if (faces.isEmpty()) {
				((ChunkFaces.Owner) chunk).defaced$setFaces(null);
			}
			changed(level, pos);
			if (removed.container() != null) {
				if (removed.container() instanceof FaceFurnace furnace && FURNACES.containsKey(level)) {
					FURNACES.get(level).remove(furnace);
				}
				removed.container().takeDown(pos.relative(side));
				contentsChanged(level, pos);
			}
			powerChanged(level, pos, side, removed.type());
		}
		return removed;
	}

	private static void play(ServerLevel level, BlockPos pos, SoundEvent sound) {
		level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
	}

	// ---- Keeping them running, saved and in sync ----

	private static void start(ServerLevel level, BlockPos pos, Direction side, StuckFace face) {
		face.attach(level, pos, side);
		if (face.container() instanceof FaceFurnace furnace) {
			FURNACES.computeIfAbsent(level, l -> new HashSet<>()).add(furnace);
		}
	}

	private static void updateLight(ServerLevel level, BlockPos pos, Map<Direction, StuckFace> faces) {
		for (Direction side : Direction.values()) {
			StuckFace face = faces.get(side);
			FaceLight.set(level, pos, side, face == null ? 0 : face.type().sourceState(face.isActive()).getLightEmission());
		}
	}

	/** Marks the chunk to be saved, updates the light and tells everyone nearby what this block looks like now. */
	public static void changed(ServerLevel level, BlockPos pos) {
		Compat.markUnsaved(level, pos);
		updateLight(level, pos, on(level, pos));
		FaceSync sync = FaceSync.ofBlocks(List.of(FaceSync.BlockFaces.of(pos, on(level, pos))));
		for (ServerPlayer player : level.getChunkSource().chunkMap.getPlayers(Compat.chunkAt(pos), false)) {
			player.connection.send(Loader.packet(sync));
		}
	}

	public static void sendChunk(ServerPlayer player, LevelChunk chunk) {
		ChunkFaces faces = ChunkFaces.of(chunk);
		if (faces != null && !faces.isEmpty()) {
			List<FaceSync.BlockFaces> blocks = new ArrayList<>();
			faces.all().forEach((pos, sides) -> blocks.add(FaceSync.BlockFaces.of(pos, sides)));
			player.connection.send(Loader.packet(FaceSync.ofBlocks(blocks)));
		}
	}

	public static void chunkLoaded(ServerLevel level, LevelChunk chunk) {
		ChunkFaces faces = ChunkFaces.of(chunk);
		if (faces != null) {
			faces.all().forEach((pos, sides) -> {
				sides.forEach((side, face) -> start(level, pos, side, face));
				updateLight(level, pos, sides);
			});
		}
	}

	/** The game saves the chunk straight after this, so anything thrown here would lose what was built in it. */
	public static void chunkUnloaded(ServerLevel level, LevelChunk chunk) {
		Set<FaceFurnace> furnaces = FURNACES.get(level);
		if (furnaces != null) {
			furnaces.removeIf(furnace -> chunk.getPos().equals(Compat.chunkAt(furnace.getBlockPos())));
		}
		ChunkFaces faces = ChunkFaces.of(chunk);
		if (faces != null) {
			faces.all().keySet().forEach(pos -> FaceLight.forget(level, pos));
		}
	}

	public static void levelClosed(ServerLevel level) {
		FURNACES.remove(level);
		FaceLight.forget(level);
	}

	public static void tick(ServerLevel level) {
		for (FaceFurnace furnace : List.copyOf(FURNACES.getOrDefault(level, Set.of()))) {
			if (level.shouldTickBlocksAt(furnace.getBlockPos())) {
				furnace.tick();
			}
		}
	}
}
