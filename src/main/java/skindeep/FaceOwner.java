package skindeep;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import skindeep.loader.Loader;

/** Every player and mob, as far as their own face is concerned. Saved with them, and known to the clients that can see them. */
public interface FaceOwner {
	/** The face that was peeled off this mob, or null if it still has it. */
	@Nullable
	MobFace skindeep$lostFace();

	/** Whether this player's face has been stolen. */
	boolean skindeep$isFaceless();

	/** Only changes this side's own idea of it. Everything on the server goes through {@link #change}. */
	void skindeep$set(@Nullable MobFace lost, boolean faceless);

	/** Changes it on the server and tells everyone who can see them, themselves included. */
	static void change(LivingEntity entity, @Nullable MobFace lost, boolean faceless) {
		((FaceOwner) entity).skindeep$set(lost, faceless);
		if (entity.level() instanceof ServerLevel level) {
			//? if >=26 {
			/*level.getChunkSource().sendToTrackingPlayersAndSelf(entity, Loader.packet(FaceSync.of(entity)));
			*///?} else {
			level.getChunkSource().broadcastAndSend(entity, Loader.packet(FaceSync.of(entity)));
			//?}
		}
	}

	/** For a player who has just started to see this entity, or who has just joined or respawned. */
	static void introduce(LivingEntity entity, ServerPlayer to) {
		FaceOwner owner = (FaceOwner) entity;
		if (owner.skindeep$lostFace() != null || owner.skindeep$isFaceless()) {
			to.connection.send(Loader.packet(FaceSync.of(entity)));
		}
	}
}
