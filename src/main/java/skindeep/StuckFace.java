package skindeep;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;
import skindeep.furnace.FaceFurnace;

/** One face stuck to one side of a block. Furnace and barrel faces also carry what is inside them. */
public final class StuckFace {
	public static final Codec<StuckFace> CODEC = RecordCodecBuilder.create(i -> i.group(
		FaceType.CODEC.fieldOf("type").forGetter(StuckFace::type),
		// Named before there were barrels. Existing worlds have it under this name.
		CompoundTag.CODEC.optionalFieldOf("furnace").forGetter(StuckFace::saveContents)
	).apply(i, StuckFace::new));

	private final FaceType type;
	@Nullable
	private CompoundTag saved;
	@Nullable
	private FaceContainer container;

	public StuckFace(FaceType type) {
		this(type, Optional.empty());
	}

	private StuckFace(FaceType type, Optional<CompoundTag> saved) {
		this.type = type;
		this.saved = saved.orElse(null);
	}

	public FaceType type() {
		return type;
	}

	@Nullable
	public FaceContainer container() {
		return container;
	}

	/** See {@link FaceContainer#isActive}. */
	public boolean isActive() {
		return container != null && container.isActive();
	}

	/** Sets up whatever is behind this face. Saved contents can only be unpacked once their level is known. */
	void attach(ServerLevel level, BlockPos pos, Direction side) {
		if (container != null) {
			return;
		}
		container = switch (type) {
			case FURNACE -> new FaceFurnace(level, pos, side);
			case BARREL -> new FaceBarrel(level, pos, side);
			default -> null;
		};
		if (container != null && saved != null) {
			container.loadContents(saved);
			saved = null;
		}
	}

	/** See {@link Compat#upgradeContents}. */
	void upgradeContents(int from) {
		if (saved != null) {
			saved = Compat.upgradeContents(saved, type == FaceType.FURNACE ? "minecraft:furnace" : "minecraft:barrel", from);
		}
	}

	private Optional<CompoundTag> saveContents() {
		return container != null ? Optional.of(container.saveContents()) : Optional.ofNullable(saved);
	}
}
