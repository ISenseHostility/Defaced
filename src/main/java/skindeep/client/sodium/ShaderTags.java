//? if sodium {
package skindeep.client.sodium;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.slf4j.LoggerFactory;
import skindeep.loader.Mods;

/**
 * Tells shader packs which block a face came from, so that they make it glow or shine like that block. Iris notes this
 * down for every block that Sodium draws, but it can't know about faces.
 *
 * <p>Iris keeps these notes in one place for a whole chunk up to Sodium 0.5, in one place for all the vertices of a block in
 * Sodium 0.6, and with each vertex since. None of that is meant for other mods, so if it is ever changed, faces go back to
 * looking plain under shaders.
 */
public abstract class ShaderTags {
	@Nullable
	private static final ShaderTags IRIS = find();

	/** Whatever is drawn next is part of this block. Iris says so again itself before each block. */
	abstract void tag(Object faces, BlockState block, byte light, int x, int y, int z) throws Throwable;

	/** The layer that the current shader pack wants for each block that it has an opinion on. */
	@Nullable
	abstract Map<?, ?> layers() throws Throwable;

	/** @param faces what they are drawn with: Sodium's buffers in version 0.5, or else its vertex consumer */
	public static void drawing(Object faces, BlockState block, BlockPos pos) {
		if (IRIS != null) {
			try {
				IRIS.tag(faces, block, (byte) block.getLightEmission(), pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
			} catch (Throwable e) {
				throw new IllegalStateException("Iris wouldn't take the block of a face", e);
			}
		}
	}

	/** Whether a shader pack wants this block to be drawn along with water and such. */
	public static boolean isTranslucent(Block block) {
		try {
			Map<?, ?> layers = IRIS == null ? null : IRIS.layers();
			return layers != null && layers.get(block) instanceof Enum<?> layer && layer.name().equals("TRANSLUCENT");
		} catch (Throwable e) {
			throw new IllegalStateException("Iris wouldn't say where to draw a face", e);
		}
	}

	@Nullable
	private static ShaderTags find() {
		if (!Mods.isInstalled("iris") && !Mods.isInstalled("oculus")) {
			return null;
		}
		try {
			MethodHandles.Lookup lookup = MethodHandles.publicLookup();
			//? if >=1.21 {
			Object settings = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings").getField("INSTANCE").get(null);
			MethodHandle ids = lookup.findVirtual(settings.getClass(), "getBlockStateIds", MethodType.methodType(Object2IntMap.class)).bindTo(settings);
			MethodHandle layers = lookup.unreflect(settings.getClass().getMethod("getBlockTypeIds")).bindTo(settings);
			try {
				return perVertex(lookup, ids, layers);
			} catch (ClassNotFoundException e) {
				return perBlock(lookup, ids, layers);
			}
			//?} else {
			/*return perChunk(lookup);
			*///?}
		} catch (ReflectiveOperationException e) {
			LoggerFactory.getLogger("skindeep").warn("This version of Iris is new to Skin Deep: shader packs won't know which blocks faces come from", e);
			return null;
		}
	}

	//? if >=1.21 {
	private static abstract class Numbered extends ShaderTags {
		/** Iris's number for each block state in the current shader pack, or null without one. */
		private final MethodHandle ids;
		private final MethodHandle layers;

		private Numbered(MethodHandle ids, MethodHandle layers) {
			this.ids = ids;
			this.layers = layers;
		}

		@Override
		void tag(Object faces, BlockState block, byte light, int x, int y, int z) throws Throwable {
			var numbers = (Object2IntMap<?>) ids.invoke();
			tag(faces, numbers == null ? -1 : numbers.getOrDefault(block, -1), light, x, y, z);
		}

		abstract void tag(Object faces, int id, byte light, int x, int y, int z) throws Throwable;

		@Override
		Map<?, ?> layers() throws Throwable {
			return (Map<?, ?>) layers.invoke();
		}
	}

	private static ShaderTags perVertex(MethodHandles.Lookup lookup, MethodHandle ids, MethodHandle layers) throws ReflectiveOperationException {
		MethodHandle setData = lookup.findVirtual(Class.forName("net.irisshaders.iris.vertices.sodium.terrain.ChunkVertexExtension"), "iris$setData",
			MethodType.methodType(void.class, byte.class, byte.class, int.class, int.class, int.class, int.class));
		return new Numbered(ids, layers) {
			@Override
			void tag(Object faces, int id, byte light, int x, int y, int z) throws Throwable {
				for (Object vertex : ((skindeep.client.sodium.mixin.ChunkVertexConsumerAccessor) faces).skindeep$vertices()) {
					setData.invoke(vertex, light, (byte) 0, id, x, y, z);
				}
			}
		};
	}

	private static ShaderTags perBlock(MethodHandles.Lookup lookup, MethodHandle ids, MethodHandle layers) throws ReflectiveOperationException {
		MethodHandle beginBlock = lookup.findVirtual(Class.forName("net.irisshaders.iris.vertices.BlockSensitiveBufferBuilder"), "beginBlock",
			MethodType.methodType(void.class, int.class, byte.class, byte.class, int.class, int.class, int.class));
		return new Numbered(ids, layers) {
			@Override
			void tag(Object faces, int id, byte light, int x, int y, int z) throws Throwable {
				beginBlock.invoke(faces, id, (byte) 0, light, x, y, z);
			}
		};
	}
	//?} else {
	/*private static ShaderTags perChunk(MethodHandles.Lookup lookup) throws ReflectiveOperationException {
		Class<?> buffers = Class.forName("net.irisshaders.iris.compat.sodium.impl.block_context.ChunkBuildBuffersExt");
		MethodHandle setBlock = lookup.findVirtual(buffers, "iris$setMaterialId", MethodType.methodType(void.class, BlockState.class, short.class, byte.class));
		return new ShaderTags() {
			@Override
			void tag(Object faces, BlockState block, byte light, int x, int y, int z) throws Throwable {
				setBlock.invoke(faces, block, (short) -1, light);
			}

			@Override
			Map<?, ?> layers() {
				return null;
			}
		};
	}
	*///?}
}
//?}
