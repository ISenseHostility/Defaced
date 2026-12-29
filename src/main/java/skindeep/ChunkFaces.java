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
import org.jetbrains.annotations.Nullable;

/** Every face stuck to blocks in one chunk. Saved with the chunk; server side only. */
public final class ChunkFaces {
	private record Entry(BlockPos pos, Direction side, StuckFace face) {
		static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
			BlockPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
			Direction.CODEC.fieldOf("side").forGetter(Entry::side),
			StuckFace.CODEC.fieldOf("face").forGetter(Entry::face)
		).apply(i, Entry::new));
	}

	public static final Codec<ChunkFaces> CODEC = Entry.CODEC.listOf().xmap(ChunkFaces::fromEntries, ChunkFaces::toEntries);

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
