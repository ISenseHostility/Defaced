package skindeep.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.BiFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import skindeep.ClientFaces;
import skindeep.Compat;
import skindeep.FaceSync;
import skindeep.FaceType;
import skindeep.SkinDeep;

/** Draws stuck faces into the chunk mesh, in place of the side of the block they cover. */
public final class FaceRenderer {
	// Corners per side as x,y,z: top left, bottom left, bottom right, top right, as seen from the front.
	private static final float[][] CORNERS = {
		{0, 0, 1, 0, 0, 0, 1, 0, 0, 1, 0, 1}, // down
		{0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0}, // up
		{1, 1, 0, 1, 0, 0, 0, 0, 0, 0, 1, 0}, // north
		{0, 1, 1, 0, 0, 1, 1, 0, 1, 1, 1, 1}, // south
		{0, 1, 0, 0, 0, 0, 0, 0, 1, 0, 1, 1}, // west
		{1, 1, 1, 1, 0, 1, 1, 0, 0, 1, 1, 0}, // east
	};

	private FaceRenderer() {
	}

	/**
	 * Whether to draw this side of a block, or null to leave it to the game. A stuck face replaces the side it covers, so
	 * that side isn't drawn. If the face is glass you can also see into the block, so its neighbours have to draw the sides
	 * it normally hides. The block's far side is still drawn, but only faces outwards: solid from outside, invisible from
	 * inside. That is the whole one-way window.
	 */
	@Nullable
	public static Boolean shouldDrawSide(BlockPos pos, Direction side) {
		if (!ClientFaces.maybeAt(pos, side)) {
			return null;
		}
		if (ClientFaces.get(pos, side) != null) {
			return false;
		}
		return ClientFaces.windowSide(pos.relative(side)) != null && ClientFaces.windowSide(pos) == null ? true : null;
	}

	//? if >=26 {
	/*private static final ThreadLocal<BlockPos> DRAWING = new ThreadLocal<>();

	/^*
	 * Remembers which block is about to be drawn on this thread, or null when that is done. When the game asks whether to
	 * draw a side, it no longer says of which block.
	 ^/
	public static void drawing(@Nullable BlockPos pos) {
		if (pos != null && ClientFaces.maybeAround(pos)) {
			DRAWING.set(pos.immutable());
		} else if (DRAWING.get() != null) {
			DRAWING.remove();
		}
	}

	@Nullable
	public static Boolean shouldDrawSide(Direction side) {
		BlockPos pos = DRAWING.get();
		return pos == null ? null : shouldDrawSide(pos, side);
	}
	*///?}

	/** Where to read the light at this position. The inside of a solid block is pitch dark, so a window uses the light in front of its glass. */
	public static BlockPos lightSource(BlockPos pos) {
		Direction window = ClientFaces.windowSide(pos);
		return window == null ? pos : pos.relative(window);
	}

	/** @param buffers where to draw a face that came from this block and has this picture on it */
	public static void render(BlockAndTintGetter region, BlockPos pos, BiFunction<BlockState, TextureAtlasSprite, VertexConsumer> buffers) {
		for (FaceSync.Side face : ClientFaces.at(pos)) {
			BlockPos front = pos.relative(face.side());
			BlockState inFront = region.getBlockState(front);
			if (!Compat.isSolid(inFront) || ClientFaces.windowSide(front) != null) {
				// As bright as the block it came from would be in this light: a jack o'lantern glows and magma is always bright.
				BlockState source = face.type().sourceState(face.active());
				//? if >=26 {
				/*int light = LevelRenderer.getLightCoords(LevelRenderer.BrightnessGetter.DEFAULT, region, source, front);
				float shade = region.cardinalLighting().byFace(face.side());
				*///?} else {
				int light = LevelRenderer.getLightColor(region, source, front);
				float shade = region.getShade(face.side(), true);
				//?}
				TextureAtlasSprite sprite = sprite(face);
				quad(buffers.apply(source, sprite), pos, face.side(), sprite, shade, light);
			}
		}
	}

	private static void quad(VertexConsumer buffer, BlockPos pos, Direction side, TextureAtlasSprite sprite, float shade, int light) {
		float x = SectionPos.sectionRelative(pos.getX());
		float y = SectionPos.sectionRelative(pos.getY());
		float z = SectionPos.sectionRelative(pos.getZ());
		float[] corner = CORNERS[side.get3DDataValue()];
		for (int i = 0; i < 4; i++) {
			float u = i < 2 ? sprite.getU0() : sprite.getU1();
			float v = i == 0 || i == 3 ? sprite.getV0() : sprite.getV1();
			//? if >=1.21 {
			buffer.addVertex(x + corner[i * 3], y + corner[i * 3 + 1], z + corner[i * 3 + 2])
				.setColor(shade, shade, shade, 1.0F)
				.setUv(u, v)
				.setLight(light)
				.setNormal(side.getStepX(), side.getStepY(), side.getStepZ());
			//?} else {
			/*buffer.vertex(x + corner[i * 3], y + corner[i * 3 + 1], z + corner[i * 3 + 2])
				.color(shade, shade, shade, 1.0F)
				.uv(u, v)
				.uv2(light)
				.normal(side.getStepX(), side.getStepY(), side.getStepZ())
				.endVertex();
			*///?}
		}
	}

	private static TextureAtlasSprite sprite(FaceSync.Side face) {
		String texture = switch (face.type()) {
			case FURNACE -> face.active() ? "furnace_front_on" : "furnace_front";
			case GLASS -> "glass";
			case SLIME -> "slime_block";
			case ICE -> "ice";
			case MAGMA -> "magma";
			case CRAFTING_TABLE -> "crafting_table_front";
			case BARREL -> face.active() ? "barrel_top_open" : "barrel_top";
			case JACK_O_LANTERN -> "jack_o_lantern";
			case REDSTONE -> "redstone_block";
			case TNT -> "tnt_side";
			case HONEY -> "honey_block_top";
		};
		//? if >=26 {
		/*var atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS);
		*///?} else {
		var atlas = Minecraft.getInstance().getModelManager().getAtlas(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
		//?}
		return atlas.getSprite(SkinDeep.vanilla("block/" + texture));
	}
}
