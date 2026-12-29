package skindeep.test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import skindeep.FaceType;
import skindeep.Faces;

/**
 * Looks at the colours on screen in the places where drawing is easiest to get wrong. The game draws the world in cubes of
 * 16 blocks, skips cubes it thinks are out of sight, and only redraws the ones it is told have changed.
 */
public class DrawingDemo extends Script {
	private static final Direction[] AROUND = {Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN};

	private static final BlockPos THICK = new BlockPos(-39, GROUND + 2, 9);

	public DrawingDemo() {
		super("drawing");
	}

	@Override
	protected boolean watchesTheScreen() {
		return true;
	}

	@Override
	protected void script() {
		openFlatWorld();
		// Changing thousands of blocks while the world is still loading can leave the client with the wrong light. That
		// happens without this mod too, so wait it out.
		after(80, () -> {
			client.options.hideGui = true;
			onServer(level -> {
				// Spectators stay where they are put, even in mid-air.
				serverPlayer().setGameMode(GameType.SPECTATOR);
				// Four walls to put a window in, each with a red block next to the window but in the next cube.
				for (Direction next : AROUND) {
					BlockPos window = window(next);
					fill(level, window.getX() - 2, window.getY() - 2, window.getZ(), window.getX() + 2, window.getY() + 2, window.getZ(), Blocks.STONE);
					level.setBlockAndUpdate(window.relative(next), Blocks.RED_CONCRETE.defaultBlockState());
				}
				// A wall two blocks thick, with red behind the place where the window will be.
				fill(level, -42, GROUND, 9, -36, GROUND + 4, 10, Blocks.STONE);
				level.setBlockAndUpdate(THICK.south(), Blocks.RED_CONCRETE.defaultBlockState());
				// A sealed tunnel two cubes long, with a magenta screen outside its far end.
				fill(level, 96, -48, -16, 111, -33, 15, Blocks.STONE);
				fill(level, 102, -42, -10, 105, -39, 14, Blocks.AIR);
				fill(level, 90, -52, 20, 117, -29, 20, Blocks.MAGENTA_CONCRETE);
				fill(level, -20, GROUND, 9, -16, GROUND + 3, 9, Blocks.STONE);
			});
		});

		// 1. A window shows the inside of the blocks around it, including those in the next cube.
		for (Direction next : AROUND) {
			BlockPos window = window(next);
			Vec3 side = Vec3.atCenterOf(window).relative(next, 0.5), eyes = side.relative(next, -2.5).add(0, 0, -3);
			after(2, () -> stare(eyes, side));
			shoot("d1-" + next.getName() + "-before");
			after(1, () -> onServer(level -> Faces.stick(level, window, Direction.NORTH, FaceType.GLASS)));
			shoot("d1-" + next.getName());
			after(1, () -> {
				Vec3 colour = middleOfScreen();
				check(colour.x > 25 && colour.x > 3 * colour.y && colour.x > 3 * colour.z,
					"a window shows the block " + next.getName() + " of it, across the edge of a cube, with light on it: " + colour);
			});
		}

		// 2. Daylight gets in through the glass, and no other way.
		after(1, () -> {
			onServer(level -> Faces.stick(level, THICK, Direction.NORTH, FaceType.GLASS));
			stare(Vec3.atCenterOf(THICK).add(0, 0, -3), Vec3.atCenterOf(THICK));
		});
		for (boolean smooth : new boolean[] {true, false}) {
			String setting = "with smooth lighting " + (smooth ? "on" : "off");
			after(1, () -> {
				client.options.ambientOcclusion().set(smooth);
				client.levelRenderer.allChanged();
			});
			after(20, () -> { });
			shoot("d2-smooth-" + smooth);
			after(1, () -> {
				Vec3 colour = middleOfScreen();
				check(colour.x > 25 && colour.x > 3 * colour.y, "a window lights up what is behind it, " + setting + ": " + colour);
			});
		}
		after(1, () -> {
			client.options.ambientOcclusion().set(true);
			client.levelRenderer.allChanged();
		});

		// 3. A window lets you see out of a place that is closed in on every side.
		after(1, () -> stare(new Vec3(103.5, -40.5, -8), new Vec3(103.5, -40.5, 15)));
		shoot("d3-sealed");
		after(1, () -> onServer(level -> Faces.stick(level, new BlockPos(103, -41, 15), Direction.NORTH, FaceType.GLASS)));
		shoot("d3-window");
		after(1, () -> {
			Vec3 colour = middleOfScreen();
			check(colour.x > 100 && colour.z > 100 && colour.y < 90, "a window in a sealed tunnel shows what is outside: " + colour);
			onServer(level -> Faces.peel(level, new BlockPos(103, -41, 15), Direction.NORTH));
		});
		shoot("d3-sealed-again");
		after(1, () -> {
			Vec3 colour = middleOfScreen();
			check(colour.x < 30 && Math.abs(colour.x - colour.y) < 3, "and taking it off leaves a dark stone wall again: " + colour);
			onServer(level -> Faces.stick(level, new BlockPos(-18, GROUND + 1, 9), Direction.NORTH, FaceType.MAGMA));
			stare(new Vec3(-17.5, GROUND + 1.5, 7.5), new Vec3(-17.5, GROUND + 1.5, 9));
		});

		// 4. Magma moves, even though there isn't a magma block in sight.
		shoot("d4-magma");
		Vec3[] seen = new Vec3[1];
		double[] change = new double[1];
		after(1, () -> seen[0] = middleOfScreen());
		watch(80, () -> change[0] = Math.max(change[0], middleOfScreen().distanceTo(seen[0])));
		after(1, () -> {
			check(seen[0].x > 1.5 * seen[0].z, "a magma face is on screen: " + seen[0]);
			check(change[0] > 3, "and it moves (colour changed by " + change[0] + ")");
			finish();
		});
	}

	/** Right at the edge of a cube, so that the block next to it is in another one. */
	private static BlockPos window(Direction next) {
		return switch (next) {
			case EAST -> new BlockPos(15, -55, 9);
			case WEST -> new BlockPos(32, -55, 9);
			case UP -> new BlockPos(8, -33, 9);
			default -> new BlockPos(40, -32, 9);
		};
	}
}
