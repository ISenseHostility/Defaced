package skindeep;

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

	/** Another explosion sets them off quickly, one after the other. */
	public static void caughtInExplosion(ServerLevel level, BlockPos pos, @Nullable LivingEntity by) {
		sides(level, pos).forEach(side -> light(level, pos, side, by, true));
	}

	private static List<Direction> sides(ServerLevel level, BlockPos pos) {
		return Faces.on(level, pos).entrySet().stream().filter(face -> face.getValue().type() == FaceType.TNT).map(face -> face.getKey()).toList();
	}

	private static boolean light(ServerLevel level, BlockPos pos, Direction side, @Nullable LivingEntity by, boolean hurry) {
		if (Faces.get(level, pos, side) != FaceType.TNT) {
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
