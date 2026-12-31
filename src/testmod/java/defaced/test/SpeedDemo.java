package defaced.test;

import defaced.FaceType;
import defaced.Faces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Measures how fast the game is next to a bare wall, and next to the same wall with 200 faces and 50 burning furnaces on it. There are 500 hoppers behind it. */
public class SpeedDemo extends Script {
	private static final int WALL_Z = 12, WIDTH = 25, HEIGHT = 10, SECONDS = 15;

	private final double[] frames = new double[2], ticks = new double[2];

	public SpeedDemo() {
		super("speed");
	}

	@Override
	protected void script() {
		openFlatWorld();
		after(80, () -> {
			client.options.framerateLimit().set(260);
			client.options.enableVsync().set(false);
		});
		after(1, () -> onServer(level -> {
			serverPlayer().setGameMode(GameType.SPECTATOR);
			fill(level, -12, GROUND, WALL_Z, 12, GROUND + HEIGHT - 1, WALL_Z, Blocks.STONE);
			// Every hopper with nothing to do looks around for something on every tick.
			fill(level, -12, GROUND, WALL_Z + 4, 12, GROUND, WALL_Z + 23, Blocks.HOPPER);
		}));
		after(20, () -> stand(0.5, GROUND + 3, -1, 0, 0));
		measure(0);
		after(1, () -> onServer(level -> {
			FaceType[] types = FaceType.values();
			for (int i = 0; i < WIDTH * HEIGHT; i++) {
				BlockPos pos = new BlockPos(i % WIDTH - 12, GROUND + i / WIDTH, WALL_Z);
				boolean furnace = i % 5 == 0;
				Faces.stick(level, pos, Direction.NORTH, furnace ? FaceType.FURNACE : types[i % types.length]);
				if (furnace) {
					Container inside = (Container) Faces.getStuck(level, pos, Direction.NORTH).container();
					inside.setItem(0, new ItemStack(Items.RAW_IRON, 64));
					inside.setItem(1, new ItemStack(Items.COAL_BLOCK));
				}
			}
		}));
		measure(1);
		shoot("p1-wall");
		after(1, () -> {
			check(true, String.format("%.1f frames a second before and %.1f after, %.2f ms for a tick before and %.2f after", frames[0], frames[1], ticks[0], ticks[1]));
			finish();
		});
	}

	private void measure(int which) {
		when("the wall to be drawn", 1200, () -> Game.hasDrawnEverything(client), () -> { });
		after(100, () -> { });
		for (int i = 0; i < SECONDS; i++) {
			after(20, () -> {
				frames[which] += client.getFps() / (double) SECONDS;
				ticks[which] += Game.tickTime(client.getSingleplayerServer()) / SECONDS;
			});
		}
	}
}
