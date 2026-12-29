package skindeep;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/** Every face stuck to blocks in one chunk. Saved with the chunk; server side only. */
public final class ChunkFaces {
	/** Every chunk is one of these. */
	public interface Owner {
		@Nullable
		ChunkFaces skindeep$faces();

		void skindeep$setFaces(@Nullable ChunkFaces faces);
	}

	private static final String KEY = "skindeep:faces", VERSION_KEY = "skindeep:data_version";

	private record Entry(BlockPos pos, Direction side, StuckFace face) {
		static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
			BlockPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
			Direction.CODEC.fieldOf("side").forGetter(Entry::side),
			StuckFace.CODEC.fieldOf("face").forGetter(Entry::face)
		).apply(i, Entry::new));
	}

	public static final Codec<ChunkFaces> CODEC = Entry.CODEC.listOf().xmap(ChunkFaces::fromEntries, ChunkFaces::toEntries);

	/** The faces in this chunk, or null if there are none. */
	@Nullable
	public static ChunkFaces of(LevelChunk chunk) {
		return ((Owner) chunk).skindeep$faces();
	}

	/** Writes a chunk's faces into the data that the game is about to save for it. */
	public static void save(LevelChunk chunk, CompoundTag data) {
		ChunkFaces faces = of(chunk);
		if (faces != null && !faces.isEmpty()) {
			CODEC.encodeStart(NbtOps.INSTANCE, faces).result().ifPresent(saved -> data.put(KEY, saved));
			data.putInt(VERSION_KEY, Compat.dataVersion());
		}
	}

	public static void load(LevelChunk chunk, CompoundTag data) {
		// Up to 0.5.0 there was only a version for Fabric, which kept them here.
		Tag saved = data.contains(KEY) ? data.get(KEY) : Compat.compound(data, "fabric:attachments").get(KEY);
		if (saved != null) {
			CODEC.parse(NbtOps.INSTANCE, saved).result().ifPresent(faces -> {
				int version = Compat.integer(data, VERSION_KEY);
				faces.faces.values().forEach(sides -> sides.values().forEach(face -> face.upgradeContents(version)));
				((Owner) chunk).skindeep$setFaces(faces);
			});
		}
	}

	private final Map<BlockPos, EnumMap<Direction, StuckFace>> faces = new HashMap<>();

	private static ChunkFaces fromEntries(List<Entry> entries) {
		ChunkFaces result = new ChunkFaces();
		entries.forEach(e -> result.put(e.pos, e.side, e.face));
		return result;
	}

	private List<Entry> toEntries() {
		List<Entry> entries = new ArrayList<>();
		faces.forEach((pos, sides) -> sides.forEach((side, face) -> entries.add(new Entry(pos, side, face))));
		return entries;
	}

	public Map<BlockPos, EnumMap<Direction, StuckFace>> all() {
		return faces;
	}

	/** The faces on one block, never null. Do not modify. */
	public Map<Direction, StuckFace> at(BlockPos pos) {
		EnumMap<Direction, StuckFace> sides = faces.get(pos);
		return sides == null ? Map.of() : sides;
	}

	public void put(BlockPos pos, Direction side, StuckFace face) {
		faces.computeIfAbsent(pos.immutable(), p -> new EnumMap<>(Direction.class)).put(side, face);
	}

	@Nullable
	public StuckFace remove(BlockPos pos, Direction side) {
		EnumMap<Direction, StuckFace> sides = faces.get(pos);
		if (sides == null) {
			return null;
		}
		StuckFace removed = sides.remove(side);
		if (sides.isEmpty()) {
			faces.remove(pos);
		}
		return removed;
	}

	public boolean isEmpty() {
		return faces.isEmpty();
	}
}
