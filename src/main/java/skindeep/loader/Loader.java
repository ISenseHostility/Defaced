package skindeep.loader;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import skindeep.FaceSync;

/** The one thing that the shared code has to ask of the loader: how to send something that the game doesn't know about. */
public final class Loader {
	private Loader() {
	}

	/** Wraps it up as a packet that the game can send like any of its own. */
	public static Packet<? super ClientGamePacketListener> packet(FaceSync sync) {
		//? if fabric && >=26 {
		/*return net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.createClientboundPacket(sync);
		*///?} elif fabric && >=1.21 {
		return net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.createS2CPacket(sync);
		//?} elif fabric {
		/*var buffer = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
		sync.write(buffer);
		return net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.createS2CPacket(skindeep.loader.fabric.SkinDeepFabric.FACES, buffer);
		*///?} elif neoforge {
		/*return new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(sync);
		*///?} else {
		/*return skindeep.loader.forge.SkinDeepForge.packet(sync);
		*///?}
	}
}
