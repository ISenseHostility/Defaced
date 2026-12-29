package skindeep;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tells a client the complete set of faces on each listed block. An empty list of sides clears that block. */
public record FaceSync(List<BlockFaces> blocks) implements CustomPacketPayload {
	public record Side(Direction side, FaceType type, boolean active) {
		static final StreamCodec<RegistryFriendlyByteBuf, Side> STREAM_CODEC = StreamCodec.composite(
			Direction.STREAM_CODEC, Side::side,
			FaceType.STREAM_CODEC, Side::type,
			ByteBufCodecs.BOOL, Side::active,
			Side::new);
	}

	public record BlockFaces(BlockPos pos, List<Side> sides) {
		static final StreamCodec<RegistryFriendlyByteBuf, BlockFaces> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, BlockFaces::pos,
			Side.STREAM_CODEC.apply(ByteBufCodecs.list(6)), BlockFaces::sides,
			BlockFaces::new);

		public static BlockFaces of(BlockPos pos, Map<Direction, StuckFace> faces) {
			List<Side> sides = new ArrayList<>();
			faces.forEach((side, face) -> sides.add(new Side(side, face.type(), face.isActive())));
			return new BlockFaces(pos, sides);
		}
	}

	public static final Type<FaceSync> TYPE = new Type<>(SkinDeep.id("faces"));
	public static final StreamCodec<RegistryFriendlyByteBuf, FaceSync> STREAM_CODEC =
		BlockFaces.STREAM_CODEC.apply(ByteBufCodecs.list()).map(FaceSync::new, FaceSync::blocks);

	@Override
	public Type<FaceSync> type() {
		return TYPE;
	}
}
