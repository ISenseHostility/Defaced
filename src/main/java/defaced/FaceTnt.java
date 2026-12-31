package defaced;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.Nullable;

/** TNT faces. A lit one jumps off its wall and goes off like any other TNT. The same things set it off as the block. */
public final class FaceTnt {
	private FaceTnt() {
	}

	/** Lights the TNT face on this side. Returns whether there was one. */
	public static boolean light(ServerLevel level, BlockPos pos, Direction side, @Nullable LivingEntity by) {
		return light(level, pos, side, by, false);
	}

	/** Lights every TNT face on a block that is powered. */
	static void lightIfPowered(ServerLevel level, BlockPos pos) {
		List<Direction> sides = sides(level, pos);
		if (!sides.isEmpty() && level.hasNeighborSignal(pos)) {
			sides.forEach(side -> light(level, pos, side, null, false));
		}
	}

	/** Newer versions have a game rule that turns TNT off. The block then stays where it is, and so does the face. */
	private static boolean allowed(ServerLevel level) {
		//? if >=26 {
		/*return level.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.TNT_EXPLODES);
		*///?} else {
		return true;
		//?}
	}

	/** Another explosion sets them off quickly, one after the other. */
	public static void caughtInExplosion(ServerLevel level, BlockPos pos, @Nullable LivingEntity by) {
		sides(level, pos).forEach(side -> light(level, pos, side, by, true));
	}

	private static List<Direction> sides(ServerLevel level, BlockPos pos) {
		return Faces.on(level, pos).entrySet().stream().filter(face -> face.getValue().type() == FaceType.TNT).map(face -> face.getKey()).toList();
	}

	private static boolean light(ServerLevel level, BlockPos pos, Direction side, @Nullable LivingEntity by, boolean hurry) {
		if (Faces.get(level, pos, side) != FaceType.TNT || !allowed(level)) {
			return false;
		}
		Faces.remove(level, pos, side);
		BlockPos front = pos.relative(side);
		PrimedTnt tnt = new PrimedTnt(level, front.getX() + 0.5, front.getY(), front.getZ() + 0.5, by);
		if (hurry) {
			tnt.setFuse(level.getRandom().nextInt(tnt.getFuse() / 4) + tnt.getFuse() / 8);
		} else {
			level.playSound(null, tnt.getX(), tnt.getY(), tnt.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
			level.gameEvent(by, GameEvent.PRIME_FUSE, front);
		}
		level.addFreshEntity(tnt);
		return true;
	}
}
