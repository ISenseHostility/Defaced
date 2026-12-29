package skindeep;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;
import skindeep.furnace.FaceFurnace;

/** The one rule of the mod: peel a face off, stick it on, and it keeps working. */
public final class Faces {
	/** Furnace faces that are loaded and need ticking. */
	private static final Map<ServerLevel, Set<FaceFurnace>> FURNACES = new HashMap<>();

	private Faces() {
	}

	// ---- Looking faces up ----

	@Nullable
	public static FaceType get(Level level, BlockPos pos, Direction side) {
		if (level.isClientSide) {
			return ClientFaces.get(level, pos, side);
		}
		StuckFace face = getStuck(level, pos, side);
		return face == null ? null : face.type();
	}

	@Nullable
	public static StuckFace getStuck(Level level, BlockPos pos, Direction side) {
		ChunkFaces faces = inChunk(level, pos);
		return faces == null ? null : faces.at(pos).get(side);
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
		return chunk == null ? null : chunk.getAttached(ModContent.CHUNK_FACES);
	}

	// ---- Peeling and sticking ----

	/** Peels whatever is on this side: a face someone stuck there, or else the block's own. Null if neither. */
	@Nullable
	public static FaceType peel(ServerLevel level, BlockPos pos, Direction side) {
		StuckFace stuck = remove(level, pos, side);
		if (stuck != null) {
			spillFurnace(level, pos, side, stuck);
			play(level, pos, SoundEvents.AXE_STRIP);
			return stuck.type();
		}

		BlockState state = level.getBlockState(pos);
		FaceType type = FaceType.on(state, side);
		if (type == null) {
			return null;
		}
		BlockEntity blockEntity = level.getBlockEntity(pos);
		CompoundTag contents = blockEntity == null ? new CompoundTag() : blockEntity.saveWithoutMetadata(level.registryAccess());
		// Taken away first so the furnace doesn't spill its contents: the blank block looks after them.
		level.removeBlockEntity(pos);
		level.setBlock(pos, ModContent.BLANK_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof BlankBlockEntity blank) {
			blank.remember(state, contents);
		}
		play(level, pos, SoundEvents.AXE_STRIP);
		return type;
	}

	/** Sticks a face on this side. A blank block that is given its own face back turns into itself again. */
	public static boolean stick(ServerLevel level, BlockPos pos, Direction side, FaceType type) {
		if (level.getBlockEntity(pos) instanceof BlankBlockEntity blank && blank.restore(level, type)) {
			play(level, pos, SoundEvents.SLIME_BLOCK_PLACE);
			return true;
		}
		if (getStuck(level, pos, side) != null || !canHoldFace(level, pos, level.getBlockState(pos))) {
			return false;
		}
		LevelChunk chunk = level.getChunkAt(pos);
		ChunkFaces faces = chunk.getAttached(ModContent.CHUNK_FACES);
		if (faces == null) {
			faces = new ChunkFaces();
			chunk.setAttached(ModContent.CHUNK_FACES, faces);
		}
		StuckFace face = new StuckFace(type);
		faces.put(pos, side, face);
		start(level, pos, side, face);
		changed(level, pos);
		play(level, pos, SoundEvents.SLIME_BLOCK_PLACE);
		return true;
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
			spillFurnace(level, pos, side, face);
			Block.popResource(level, pos, ModContent.looseFace(face.type()));
		}
	}

	@Nullable
	private static StuckFace remove(ServerLevel level, BlockPos pos, Direction side) {
		LevelChunk chunk = level.getChunkAt(pos);
		ChunkFaces faces = chunk.getAttached(ModContent.CHUNK_FACES);
		StuckFace removed = faces == null ? null : faces.remove(pos, side);
		if (removed != null) {
			if (faces.isEmpty()) {
				chunk.removeAttached(ModContent.CHUNK_FACES);
			}
			changed(level, pos);
		}
		return removed;
	}

	private static void spillFurnace(ServerLevel level, BlockPos pos, Direction side, StuckFace face) {
		if (face.furnace() != null) {
			Set<FaceFurnace> furnaces = FURNACES.get(level);
			if (furnaces != null) {
				furnaces.remove(face.furnace());
			}
			face.furnace().takeDown(pos.relative(side));
		}
	}

	private static void play(ServerLevel level, BlockPos pos, SoundEvent sound) {
		level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
	}

	// ---- Keeping them running, saved and in sync ----

	private static void start(ServerLevel level, BlockPos pos, Direction side, StuckFace face) {
		face.attach(level, pos, side);
		if (face.furnace() != null) {
			FURNACES.computeIfAbsent(level, l -> new HashSet<>()).add(face.furnace());
		}
	}

	/** Marks the chunk to be saved and tells everyone nearby what this block looks like now. */
	public static void changed(ServerLevel level, BlockPos pos) {
		level.getChunkAt(pos).setUnsaved(true);
		ChunkFaces faces = inChunk(level, pos);
		FaceSync sync = new FaceSync(List.of(FaceSync.BlockFaces.of(pos.immutable(), faces == null ? Map.of() : faces.at(pos))));
		for (ServerPlayer player : PlayerLookup.tracking(level, pos)) {
			ServerPlayNetworking.send(player, sync);
		}
	}

	public static void sendChunk(ServerPlayer player, LevelChunk chunk) {
		ChunkFaces faces = chunk.getAttached(ModContent.CHUNK_FACES);
		if (faces != null && !faces.isEmpty()) {
			List<FaceSync.BlockFaces> blocks = new ArrayList<>();
			faces.all().forEach((pos, sides) -> blocks.add(FaceSync.BlockFaces.of(pos, sides)));
			ServerPlayNetworking.send(player, new FaceSync(blocks));
		}
	}

	static void registerEvents() {
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
			ChunkFaces faces = chunk.getAttached(ModContent.CHUNK_FACES);
			if (faces != null) {
				faces.all().forEach((pos, sides) -> sides.forEach((side, face) -> start(level, pos, side, face)));
			}
		});
		// Vanilla saves the chunk straight after this, so anything thrown here would lose what was built in it.
		ServerChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> {
			Set<FaceFurnace> furnaces = FURNACES.get(level);
			if (furnaces != null) {
				furnaces.removeIf(furnace -> chunk.getPos().equals(new ChunkPos(furnace.getBlockPos())));
			}
		});
		ServerWorldEvents.UNLOAD.register((server, level) -> FURNACES.remove(level));
		ServerTickEvents.END_WORLD_TICK.register(level -> {
			for (FaceFurnace furnace : List.copyOf(FURNACES.getOrDefault(level, Set.of()))) {
				if (level.shouldTickBlocksAt(furnace.getBlockPos())) {
					furnace.tick();
				}
			}
		});
	}
}
