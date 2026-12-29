package skindeep.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import skindeep.ClientFaces;
import skindeep.FaceSync;
import skindeep.FaceType;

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

	/** Where to read the light at this position. The inside of a solid block is pitch dark, so a window uses the light in front of its glass. */
	public static BlockPos lightSource(BlockPos pos) {
		Direction window = ClientFaces.windowSide(pos);
		return window == null ? pos : pos.relative(window);
	}

	/** @param buffers where to draw a face that came from this block */
	public static void render(BlockAndTintGetter region, BlockPos pos, Function<BlockState, VertexConsumer> buffers) {
		for (FaceSync.Side face : ClientFaces.at(pos)) {
			BlockPos front = pos.relative(face.side());
			BlockState inFront = region.getBlockState(front);
			if (!inFront.isSolidRender(region, front) || ClientFaces.windowSide(front) != null) {
				// As bright as the block it came from would be in this light: a jack o'lantern glows and magma is always bright.
				BlockState source = face.type().sourceState(face.active());
				int light = LevelRenderer.getLightColor(region, source, front);
				quad(buffers.apply(source), pos, face.side(), sprite(face), region.getShade(face.side(), true), light);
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
			buffer.addVertex(x + corner[i * 3], y + corner[i * 3 + 1], z + corner[i * 3 + 2])
				.setColor(shade, shade, shade, 1.0F)
				.setUv(u, v)
				.setLight(light)
				.setNormal(side.getStepX(), side.getStepY(), side.getStepZ());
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
		return Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS)
			.getSprite(ResourceLocation.withDefaultNamespace("block/" + texture));
	}
}
