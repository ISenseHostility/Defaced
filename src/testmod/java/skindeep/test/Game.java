package skindeep.test;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** What tests and scripts ask of the game that isn't called the same in every version. */
final class Game {
	private Game() {
	}

	static <T extends Entity> T create(EntityType<T> type, Level level) {
		//? if >=26 {
		/*return type.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
		*///?} else {
		return type.create(level);
		//?}
	}

	static void move(Entity entity, double x, double y, double z, float yaw, float pitch) {
		//? if >=26 {
		/*entity.snapTo(x, y, z, yaw, pitch);
		*///?} else {
		entity.moveTo(x, y, z, yaw, pitch);
		//?}
	}
}
