package skindeep;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * The mod's only packet, from the server to a client. It holds the complete set of faces on each listed block, where no
 * sides at all clears the block, and what is up with the face of each listed player or mob.
 */
public record FaceSync(List<BlockFaces> blocks, List<OwnFace> entities)
	//? if >=1.21
	implements net.minecraft.network.protocol.common.custom.CustomPacketPayload
{
	public record Side(Direction side, FaceType type, boolean active) {
	}

	public record BlockFaces(BlockPos pos, List<Side> sides) {
		public static BlockFaces of(BlockPos pos, Map<Direction, StuckFace> faces) {
			List<Side> sides = new ArrayList<>();
			faces.forEach((side, face) -> sides.add(new Side(side, face.type(), face.isActive())));
			return new BlockFaces(pos.immutable(), sides);
		}
	}

	/** See {@link FaceOwner}. */
	public record OwnFace(int entity, @Nullable MobFace lost, boolean faceless) {
		public static OwnFace of(LivingEntity entity) {
			FaceOwner owner = (FaceOwner) entity;
			return new OwnFace(entity.getId(), owner.skindeep$lostFace(), owner.skindeep$isFaceless());
		}
	}

	public static FaceSync ofBlocks(List<BlockFaces> blocks) {
		return new FaceSync(blocks, List.of());
	}

	public static FaceSync of(LivingEntity entity) {
		return new FaceSync(List.of(), List.of(OwnFace.of(entity)));
	}

	//? if >=1.21 {
	public static final Type<FaceSync> TYPE = new Type<>(SkinDeep.id("faces"));
	public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, FaceSync> STREAM_CODEC =
		net.minecraft.network.codec.StreamCodec.of((buffer, sync) -> sync.write(buffer), FaceSync::read);

	@Override
	public Type<FaceSync> type() {
		return TYPE;
	}
	//?}

	public void write(FriendlyByteBuf buffer) {
		buffer.writeVarInt(blocks.size());
		for (BlockFaces block : blocks) {
			buffer.writeBlockPos(block.pos);
			buffer.writeVarInt(block.sides.size());
			for (Side side : block.sides) {
				buffer.writeEnum(side.side);
				buffer.writeEnum(side.type);
				buffer.writeBoolean(side.active);
			}
		}
		buffer.writeVarInt(entities.size());
		for (OwnFace face : entities) {
			buffer.writeVarInt(face.entity);
			buffer.writeVarInt(face.lost == null ? 0 : 1 + face.lost.ordinal());
			buffer.writeBoolean(face.faceless);
		}
	}

	public static FaceSync read(FriendlyByteBuf buffer) {
		List<BlockFaces> blocks = new ArrayList<>();
		for (int left = buffer.readVarInt(); left > 0; left--) {
			BlockPos pos = buffer.readBlockPos();
			List<Side> sides = new ArrayList<>();
			for (int more = buffer.readVarInt(); more > 0; more--) {
				sides.add(new Side(buffer.readEnum(Direction.class), buffer.readEnum(FaceType.class), buffer.readBoolean()));
			}
			blocks.add(new BlockFaces(pos, sides));
		}
		List<OwnFace> entities = new ArrayList<>();
		for (int left = buffer.readVarInt(); left > 0; left--) {
			int entity = buffer.readVarInt(), lost = buffer.readVarInt();
			entities.add(new OwnFace(entity, lost == 0 ? null : MobFace.values()[lost - 1], buffer.readBoolean()));
		}
		return new FaceSync(blocks, entities);
	}
}
