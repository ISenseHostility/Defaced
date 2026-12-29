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

/** One face stuck to one side of a block. Furnace faces also carry their own working furnace. */
public final class StuckFace {
	public static final Codec<StuckFace> CODEC = RecordCodecBuilder.create(i -> i.group(
		FaceType.CODEC.fieldOf("type").forGetter(StuckFace::type),
		CompoundTag.CODEC.optionalFieldOf("furnace").forGetter(StuckFace::saveFurnace)
	).apply(i, StuckFace::new));

	private final FaceType type;
	@Nullable
	private CompoundTag savedFurnace;
	@Nullable
	private FaceFurnace furnace;

	public StuckFace(FaceType type) {
		this(type, Optional.empty());
	}

	private StuckFace(FaceType type, Optional<CompoundTag> savedFurnace) {
		this.type = type;
		this.savedFurnace = savedFurnace.orElse(null);
	}

	public FaceType type() {
		return type;
	}

	@Nullable
	public FaceFurnace furnace() {
		return furnace;
	}

	public boolean isLit() {
		return furnace != null && furnace.isBurning();
	}

	/** Starts the furnace behind this face. Saved furnaces can only be rebuilt once their level is known. */
	void attach(ServerLevel level, BlockPos pos, Direction side) {
		if (type == FaceType.FURNACE && furnace == null) {
			furnace = new FaceFurnace(level, pos, side);
			if (savedFurnace != null) {
				furnace.loadCustomOnly(savedFurnace, level.registryAccess());
				savedFurnace = null;
			}
		}
	}

	private Optional<CompoundTag> saveFurnace() {
		return furnace != null ? Optional.of(furnace.save()) : Optional.ofNullable(savedFurnace);
	}
}
