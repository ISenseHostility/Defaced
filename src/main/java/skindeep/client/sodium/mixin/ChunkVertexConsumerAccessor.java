//? if sodium && >=1.21 {
package skindeep.client.sodium.mixin;

import net.caffeinemc.mods.sodium.client.render.chunk.compile.buffers.ChunkVertexConsumer;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexEncoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ChunkVertexConsumer.class, remap = false)
public interface ChunkVertexConsumerAccessor {
	/** The four corners it fills in, over and over. */
	@Accessor("vertices")
	ChunkVertexEncoder.Vertex[] skindeep$vertices();
}
//?}
