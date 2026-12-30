//? if sodium {
package defaced.client.sodium;

import defaced.loader.Mods;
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

/**
 * Tells shader packs which block a face came from, so that they make it glow or shine like that block. Iris notes this
 * down for every block that Sodium draws, but it can't know about faces.
 *
 * <p>Iris keeps these notes in one place for a whole chunk up to Sodium 0.5 and in its own first versions for Sodium 0.6, in one
 * place for all the vertices of a block in later ones, and with each vertex since Sodium 0.8. None of that is meant for other mods, so if it is ever changed, faces go back to
 * looking plain under shaders.
 */
public abstract class ShaderTags {
	@Nullable
	private static final ShaderTags IRIS = find();

	/** Whatever is drawn next is part of this block. Iris says so again itself before each block. */
	abstract void tag(Object buffers, Object faces, BlockState block, byte light, int x, int y, int z) throws Throwable;

	/** The layer that the current shader pack wants for each block that it has an opinion on. */
	@Nullable
	abstract Map<?, ?> layers() throws Throwable;

	/**
	 * @param buffers Sodium's, for the whole chunk
	 * @param faces what the faces are drawn with, or null if that still has to be made
	 */
	public static void drawing(Object buffers, @Nullable Object faces, BlockState block, BlockPos pos) {
		if (IRIS != null) {
			try {
				IRIS.tag(buffers, faces, block, (byte) block.getLightEmission(), pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15);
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
			LoggerFactory.getLogger("defaced").warn("This version of Iris is new to Defaced: shader packs won't know which blocks faces come from", e);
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
		void tag(Object buffers, Object faces, BlockState block, byte light, int x, int y, int z) throws Throwable {
			var numbers = (Object2IntMap<?>) ids.invoke();
			tag(buffers, faces, numbers == null ? -1 : numbers.getOrDefault(block, -1), light, x, y, z);
		}

		abstract void tag(Object buffers, Object faces, int id, byte light, int x, int y, int z) throws Throwable;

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
			void tag(Object buffers, Object faces, int id, byte light, int x, int y, int z) throws Throwable {
				for (Object vertex : ((defaced.client.sodium.mixin.ChunkVertexConsumerAccessor) faces).defaced$vertices()) {
					setData.invoke(vertex, light, (byte) 0, id, x, y, z);
				}
			}
		};
	}

	private static ShaderTags perBlock(MethodHandles.Lookup lookup, MethodHandle ids, MethodHandle layers) throws ReflectiveOperationException {
		Class<?> sensitive = Class.forName("net.irisshaders.iris.vertices.BlockSensitiveBufferBuilder");
		MethodHandle beginBlock = lookup.findVirtual(sensitive, "beginBlock",
			MethodType.methodType(void.class, int.class, byte.class, byte.class, int.class, int.class, int.class));
		return new Numbered(ids, layers) {
			@Override
			void tag(Object buffers, Object faces, int id, byte light, int x, int y, int z) throws Throwable {
				Object keeper = sensitive.isInstance(faces) ? faces : buffers;
				if (sensitive.isInstance(keeper)) {
					beginBlock.invoke(keeper, id, (byte) 0, light, x, y, z);
				}
			}
		};
	}
	//?} else {
	/*private static ShaderTags perChunk(MethodHandles.Lookup lookup) throws ReflectiveOperationException {
		MethodHandle setBlock;
		try {
			setBlock = lookup.findVirtual(Class.forName("net.irisshaders.iris.compat.sodium.impl.block_context.ChunkBuildBuffersExt"),
				"iris$setMaterialId", MethodType.methodType(void.class, BlockState.class, short.class, byte.class));
		} catch (ClassNotFoundException e) {
			// Up to Iris 1.6 it had another name, and didn't know how much light a block gives.
			setBlock = MethodHandles.dropArguments(lookup.findVirtual(Class.forName("net.coderbot.iris.compat.sodium.impl.block_context.ChunkBuildBuffersExt"),
				"iris$setMaterialId", MethodType.methodType(void.class, BlockState.class, short.class)), 3, byte.class);
		}
		MethodHandle tag = setBlock;
		return new ShaderTags() {
			@Override
			void tag(Object buffers, Object faces, BlockState block, byte light, int x, int y, int z) throws Throwable {
				tag.invoke(buffers, block, (short) -1, light);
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
