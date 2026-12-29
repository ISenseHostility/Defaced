package skindeep.client.sodium;

import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.slf4j.LoggerFactory;
import skindeep.client.sodium.mixin.ChunkVertexConsumerAccessor;

/**
 * Tells shader packs which block a face came from, so that they make it glow or shine like that block. Iris notes this
 * down for every block that Sodium draws, but it can't know about faces.
 *
 * <p>Iris keeps these notes in one place for all the vertices of a block up to Sodium 0.6, and with each vertex since.
 * Neither is meant for other mods, so if they are ever changed, faces go back to looking plain under shaders.
 */
public abstract class ShaderTags {
	@Nullable
	private static final ShaderTags IRIS = find();

	/** Iris's number for each block state in the current shader pack, or null without one. */
	private final MethodHandle blockIds;

	private ShaderTags(MethodHandle blockIds) {
		this.blockIds = blockIds;
	}

	/** Whatever this draws next is part of this block. Sodium and Iris say so again themselves before each block they draw. */
	public static void drawing(VertexConsumer faces, BlockState block, BlockPos pos) {
		if (IRIS != null) {
			try {
				@SuppressWarnings("unchecked")
				var ids = (Object2IntMap<BlockState>) IRIS.blockIds.invoke();
				IRIS.tag(faces, ids == null ? -1 : ids.getOrDefault(block, -1), (byte) block.getLightEmission(), pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
			} catch (Throwable e) {
				throw new IllegalStateException("Iris wouldn't take the block of a face", e);
			}
		}
	}

	abstract void tag(VertexConsumer faces, int id, byte light, int x, int y, int z) throws Throwable;

	@Nullable
	private static ShaderTags find() {
		if (!FabricLoader.getInstance().isModLoaded("iris")) {
			return null;
		}
		try {
			MethodHandles.Lookup lookup = MethodHandles.publicLookup();
			Class<?> settings = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings");
			MethodHandle blockIds = lookup.findVirtual(settings, "getBlockStateIds", MethodType.methodType(Object2IntMap.class))
				.bindTo(settings.getField("INSTANCE").get(null));
			try {
				return perVertex(lookup, blockIds);
			} catch (ClassNotFoundException e) {
				return perBlock(lookup, blockIds);
			}
		} catch (ReflectiveOperationException e) {
			LoggerFactory.getLogger("skindeep").warn("This version of Iris is new to Skin Deep: shader packs won't know which blocks faces come from", e);
			return null;
		}
	}

	private static ShaderTags perVertex(MethodHandles.Lookup lookup, MethodHandle blockIds) throws ReflectiveOperationException {
		MethodHandle setData = lookup.findVirtual(Class.forName("net.irisshaders.iris.vertices.sodium.terrain.ChunkVertexExtension"), "iris$setData",
			MethodType.methodType(void.class, byte.class, byte.class, int.class, int.class, int.class, int.class));
		return new ShaderTags(blockIds) {
			@Override
			void tag(VertexConsumer faces, int id, byte light, int x, int y, int z) throws Throwable {
				for (Object vertex : ((ChunkVertexConsumerAccessor) faces).skindeep$vertices()) {
					setData.invoke(vertex, light, (byte) 0, id, x, y, z);
				}
			}
		};
	}

	private static ShaderTags perBlock(MethodHandles.Lookup lookup, MethodHandle blockIds) throws ReflectiveOperationException {
		MethodHandle beginBlock = lookup.findVirtual(Class.forName("net.irisshaders.iris.vertices.BlockSensitiveBufferBuilder"), "beginBlock",
			MethodType.methodType(void.class, int.class, byte.class, byte.class, int.class, int.class, int.class));
		return new ShaderTags(blockIds) {
			@Override
			void tag(VertexConsumer faces, int id, byte light, int x, int y, int z) throws Throwable {
				beginBlock.invoke(faces, id, (byte) 0, light, x, y, z);
			}
		};
	}
}
