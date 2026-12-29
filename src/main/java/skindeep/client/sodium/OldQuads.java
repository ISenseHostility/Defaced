//? if sodium && <1.21 {
/*package skindeep.client.sodium;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.caffeinemc.mods.sodium.client.model.quad.properties.ModelQuadFacing;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.buffers.ChunkModelBuilder;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.material.Material;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexEncoder;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/^* Hands a face over to Sodium in the only way that its older versions accept: four corners at a time, in its own format. ^/
public final class OldQuads implements VertexConsumer {
	private final ChunkModelBuilder chunk;
	private final Material material;
	private final ChunkVertexEncoder.Vertex[] corners = ChunkVertexEncoder.Vertex.uninitializedQuad();
	private ModelQuadFacing facing = ModelQuadFacing.UNASSIGNED;
	private int corner;

	public OldQuads(ChunkModelBuilder chunk, Material material, TextureAtlasSprite sprite) {
		this.chunk = chunk;
		this.material = material;
		// It only keeps animations going for pictures that it has been told are in view.
		chunk.addSprite(sprite);
	}

	@Override
	public VertexConsumer vertex(double x, double y, double z) {
		corners[corner].x = (float) x;
		corners[corner].y = (float) y;
		corners[corner].z = (float) z;
		return this;
	}

	/^* Faces have no colour of their own, only shade. That goes where the opacity would be. ^/
	@Override
	public VertexConsumer color(int red, int green, int blue, int alpha) {
		corners[corner].color = red << 24 | 0xFFFFFF;
		return this;
	}

	@Override
	public VertexConsumer uv(float u, float v) {
		corners[corner].u = u;
		corners[corner].v = v;
		return this;
	}

	@Override
	public VertexConsumer overlayCoords(int u, int v) {
		return this;
	}

	@Override
	public VertexConsumer uv2(int block, int sky) {
		corners[corner].light = sky << 16 | block;
		return this;
	}

	@Override
	public VertexConsumer normal(float x, float y, float z) {
		facing = ModelQuadFacing.fromDirection(Direction.getNearest(x, y, z));
		return this;
	}

	@Override
	public void endVertex() {
		if (++corner == 4) {
			chunk.getVertexBuffer(facing).push(corners, material);
			corner = 0;
		}
	}

	@Override
	public void defaultColor(int red, int green, int blue, int alpha) {
	}

	@Override
	public void unsetDefaultColor() {
	}
}
*///?}
