package skindeep;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import org.jetbrains.annotations.Nullable;

/**
 * A face that can be peeled off its source block and stuck onto another one.
 *
 * <p>Anything that acts through "the block you are standing on" (bouncing, sliding, burning) or that just glows works from
 * {@link #sourceState} alone, so a face like that only needs a line here plus a texture, item models and a name.
 */
public enum FaceType implements StringRepresentable {
	FURNACE("furnace", Blocks.FURNACE, BlockStateProperties.HORIZONTAL_FACING),
	GLASS("glass", Blocks.GLASS, null),
	SLIME("slime", Blocks.SLIME_BLOCK, null),
	ICE("ice", Blocks.ICE, null),
	MAGMA("magma", Blocks.MAGMA_BLOCK, null),
	CRAFTING_TABLE("crafting_table", Blocks.CRAFTING_TABLE, null),
	BARREL("barrel", Blocks.BARREL, BlockStateProperties.FACING),
	JACK_O_LANTERN("jack_o_lantern", Blocks.JACK_O_LANTERN, BlockStateProperties.HORIZONTAL_FACING),
	REDSTONE("redstone", Blocks.REDSTONE_BLOCK, null),
	TNT("tnt", Blocks.TNT, null),
	HONEY("honey", Blocks.HONEY_BLOCK, null);

	public static final Codec<FaceType> CODEC = StringRepresentable.fromEnum(FaceType::values);
	private static final IntFunction<FaceType> BY_ID = ByIdMap.continuous(FaceType::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
	public static final StreamCodec<ByteBuf, FaceType> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, FaceType::ordinal);

	private final String name;
	private final Block source;
	/** Says which side of the source block has the face on it. Null if they all do. */
	@Nullable
	private final DirectionProperty front;

	FaceType(String name, Block source, @Nullable DirectionProperty front) {
		this.name = name;
		this.source = source;
		this.front = front;
	}

	/** The face you would get by peeling this side of the block, or null if there is nothing to peel. */
	@Nullable
	public static FaceType on(BlockState state, Direction side) {
		FaceType type = from(state);
		return type != null && type.front != null && state.getValue(type.front) != side ? null : type;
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

	/** The source block while it is in use: a burning furnace, or an open barrel. */
	public BlockState sourceState(boolean active) {
		return sourceState().trySetValue(BlockStateProperties.LIT, active).trySetValue(BlockStateProperties.OPEN, active);
	}

	/** Whether right-clicking it opens a screen. */
	public boolean opens() {
		return this == FURNACE || this == CRAFTING_TABLE || this == BARREL;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
