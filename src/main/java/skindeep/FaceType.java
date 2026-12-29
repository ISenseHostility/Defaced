package skindeep;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * A face that can be peeled off its source block and stuck onto another one.
 *
 * <p>Anything that acts through "the block you are standing on" (bouncing, sliding, burning) works from
 * {@link #sourceState()} alone, so a new floor face only needs a line here plus an item model and a name.
 */
public enum FaceType implements StringRepresentable {
	FURNACE("furnace", Blocks.FURNACE),
	GLASS("glass", Blocks.GLASS),
	SLIME("slime", Blocks.SLIME_BLOCK),
	ICE("ice", Blocks.ICE),
	MAGMA("magma", Blocks.MAGMA_BLOCK);

	public static final Codec<FaceType> CODEC = StringRepresentable.fromEnum(FaceType::values);
	private static final IntFunction<FaceType> BY_ID = ByIdMap.continuous(FaceType::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
	public static final StreamCodec<ByteBuf, FaceType> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, FaceType::ordinal);

	private final String name;
	private final Block source;

	FaceType(String name, Block source) {
		this.name = name;
		this.source = source;
	}

	/** The face you would get by peeling this side of the block, or null if there is nothing to peel. */
	@Nullable
	public static FaceType on(BlockState state, Direction side) {
		FaceType type = from(state);
		return type == FURNACE && state.getValue(AbstractFurnaceBlock.FACING) != side ? null : type;
	}

	/** The face this block carries, whichever side it is on. */
	@Nullable
	public static FaceType from(BlockState state) {
		for (FaceType type : values()) {
			if (state.is(type.source)) {
				return type;
			}
		}
		return null;
	}

	public BlockState sourceState() {
		return source.defaultBlockState();
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
