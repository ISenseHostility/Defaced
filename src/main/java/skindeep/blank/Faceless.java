package skindeep.blank;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.player.Player;
import skindeep.FaceOwner;

/**
 * Players whose face has been stolen. Their own pets and iron golems take them for a stranger and attack
 * (see {@link FacelessTargetGoal}). They get a new face when they respawn, so losing one is never for good.
 */
public final class Faceless {
	private static final double CALMING_DISTANCE = 64;

	private Faceless() {
	}

	/** Known to clients too. */
	public static boolean is(Player player) {
		return ((FaceOwner) player).skindeep$isFaceless();
	}

	static void loseFace(ServerPlayer player) {
		FaceOwner.change(player, null, true);
	}

	/** Gives the player's face back and calms everyone who had turned on them. */
	public static void restore(ServerPlayer player) {
		FaceOwner.change(player, null, false);
		// Vanilla golems and wolves hold a grudge for up to 39 seconds, even against someone they would no longer attack.
		List<Mob> angry = player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(CALMING_DISTANCE),
			mob -> FacelessTargetGoal.knows(mob, player) && mob instanceof NeutralMob neutral && isGrudgeAgainst(player, neutral));
		angry.forEach(mob -> ((NeutralMob) mob).stopBeingAngry());
		player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.PLAYERS, 1.0F, 1.0F);
	}

	private static boolean isGrudgeAgainst(Player player, NeutralMob mob) {
		//? if >=26 {
		/*return mob.getPersistentAngerTarget() != null && mob.getPersistentAngerTarget().matches(player);
		*///?} else {
		return player.getUUID().equals(mob.getPersistentAngerTarget());
		//?}
	}
}
