package defaced.test;

import com.mojang.blaze3d.platform.NativeImage;
import defaced.FaceType;
import defaced.Faces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Compares each face, stuck on stone, with the real block it came from. Made for playing with shader packs, which treat
 * blocks differently depending on what they are told is being drawn. The face is in one picture with a real block on
 * either side, because packs keep changing the brightness. Many also darken the edges of the screen, so everything is
 * measured against the plain stone above it. How much the two real blocks differ is how much means nothing.
 */
public class ShadersDemo extends Script {
	private static final int WALL_Z = 9;
	/** How far apart things are on the wall, and how far away the camera is. */
	private static final int APART = 2;
	private static final double AWAY = 2.6;
	/** Draws only this face, or puts real blocks in the place of all faces, to find out where something comes from. */
	private static final String ONLY = System.getProperty("defaced.only", "");
	private static final boolean REAL = Boolean.getBoolean("defaced.real");

	public ShadersDemo() {
		super("shaders");
	}

	@Override
	protected boolean watchesTheScreen() {
		return true;
	}

	@Override
	protected void script() {
		openFlatWorld();
		after(80, () -> { });
		// When a block gives light in a chunk whose own light is still waiting in line, Minecraft forgets the block's. So this
		// joins the line a few times, and goes on once it has been its turn.
		boolean[] turn = {false};
		for (int i = 0; i < 3; i++) {
			after(20, () -> {
				turn[0] = false;
				client.level.queueLightUpdate(() -> turn[0] = true);
			});
			when("the light of the world to settle", 1200, () -> turn[0], () -> { });
		}
		after(1, () -> {
			Game.hideGui(client, true);
			client.options.fov().set(70);
			// Flying would make the view wider.
			client.options.fovEffectScale().set(0.0);
			onServer(level -> {
				serverPlayer().setGameMode(GameType.SPECTATOR);
				fill(level, -4, GROUND, WALL_Z, 170, GROUND + 4, WALL_Z + 1, Blocks.STONE);
				for (FaceType type : FaceType.values()) {
					for (int i = -1; i <= 1; i++) {
						BlockPos pos = middle(type).east(i * APART);
						// Leaves are drawn just before the block to the east of them. Shader packs make leaves sway and glow.
						level.setBlockAndUpdate(pos.west(), Blocks.OAK_LEAVES.defaultBlockState()
							.setValue(LeavesBlock.PERSISTENT, true));
						if (i == 0 && !REAL) {
							Faces.stick(level, pos, Direction.NORTH, type);
						} else {
							level.setBlockAndUpdate(pos, type.sourceState());
						}
					}
				}
			});
			stand(0, GROUND + 1, 0, 0, 0);
		});
		when("shaders to load", 1200, () -> Game.hasDrawnEverything(client), () -> { });
		for (boolean night : new boolean[] {false, true}) {
			after(1, () -> onServer(level -> Game.setTime(level, night ? 18000 : 5000)));
			for (FaceType type : FaceType.values()) {
				if (!ONLY.isEmpty() && !ONLY.equals(type.getSerializedName())) {
					continue;
				}
				Vec3 at = Vec3.atCenterOf(middle(type)).relative(Direction.NORTH, 0.5);
				after(1, () -> stare(at.add(0, 0, -AWAY), at));
				shoot("s-" + (night ? "night-" : "day-") + type.getSerializedName());
				after(0, () -> compare(type, night));
				if (night && type == FaceType.JACK_O_LANTERN) {
					// Light takes many frames to arrive, and shader packs are slow here.
					for (int i = 1; i <= 20; i++) {
						int seconds = i * 3;
						after(60, () -> { });
						waitForPicture();
						after(0, () -> lanternLight(middle(type), seconds, false));
					}
					after(1, () -> lanternLight(middle(type), 61, true));
				}
			}
		}
		after(1, () -> {
			onServer(level -> Game.setTime(level, 5000));
			stand(72, GROUND + 6, -14, 0, 10);
		});
		shoot("s0-wall");
		after(1, this::finish);
	}

	private boolean lit;

	/** Whether the light of the lanterns is drawn on both sides of the edge between two chunks. */
	private void lanternLight(BlockPos middle, int seconds, boolean last) {
		if (lit) {
			return;
		}
		StringBuilder light = new StringBuilder(), server = new StringBuilder();
		for (int i = 4; i >= -4; i--) {
			light.append(client.level.getBrightness(LightLayer.BLOCK, middle.north().above().east(i))).append(' ');
			server.append(client.getSingleplayerServer().overworld().getBrightness(LightLayer.BLOCK, middle.north().above().east(i))).append(' ');
		}
		look(image -> {
			double left = brightness(image, APART), right = brightness(image, -APART);
			lit = Math.min(left, right) > 0.8 * Math.max(left, right) && light.toString().startsWith("11 12 13 12 13 12 13 12 11");
			String result = String.format("the lanterns light the wall on both sides after %d s: %.0f and %.0f, light %s, on the server %s, %d fps",
				seconds, left, right, light, server, client.getFps());
			if (lit || last) {
				check(lit, result);
			} else {
				System.out.println("[DEMO] SEE  not yet, " + result);
			}
		});
	}

	private static BlockPos middle(FaceType type) {
		return new BlockPos(type.ordinal() * 16, GROUND + 2, WALL_Z);
	}

	private void compare(FaceType type, boolean night) {
		look(image -> {
			int[] left = pixels(image, APART), face = pixels(image, 0), right = pixels(image, -APART);
			double middle = brightness(image, 0);
			scale(left, middle / brightness(image, APART));
			scale(right, middle / brightness(image, -APART));
			double noise = difference(left, right), difference = Math.min(difference(left, face), difference(face, right));
			String result = String.format("%s by %s: blocks %s and %s, face %s, difference %.1f, noise %.1f", type, night ? "night" : "day",
				colour(left), colour(right), colour(face), difference, noise);
			if (type == FaceType.GLASS || type == FaceType.SLIME || type == FaceType.ICE || type == FaceType.HONEY) {
				// You can see into these blocks, but there is stone right behind the faces.
				System.out.println("[DEMO] SEE  " + result);
			} else {
				check(difference < noise + 5, result);
			}
		});
	}

	/** The colours of the pixels of the texture this many blocks to the left of the middle of the screen, leaving out the edge. */
	private static int[] pixels(NativeImage image, int left) {
		return pixels(image, left, 0);
	}

	private static int[] pixels(NativeImage image, int left, int up) {
		double block = image.getHeight() / 2.0 / Math.tan(Math.toRadians(35)) / AWAY;
		int[] pixels = new int[14 * 14];
		for (int i = 0; i < pixels.length; i++) {
			double x = (i % 14 + 1.5) / 16 - 0.5 - left, y = (i / 14 + 1.5) / 16 - 0.5 - up;
			pixels[i] = Game.pixel(image, (int) (image.getWidth() / 2.0 + x * block), (int) (image.getHeight() / 2.0 + y * block));
		}
		return pixels;
	}

	/** How bright the stone above a block is. */
	private static double brightness(NativeImage image, int left) {
		double sum = 0;
		for (int pixel : pixels(image, left, 1)) {
			sum += (pixel & 255) + (pixel >> 8 & 255) + (pixel >> 16 & 255);
		}
		return Math.max(sum, 1);
	}

	private static void scale(int[] pixels, double by) {
		for (int i = 0; i < pixels.length; i++) {
			int scaled = 0;
			for (int shift = 0; shift < 24; shift += 8) {
				scaled |= (int) Math.min(255, Math.round((pixels[i] >> shift & 255) * by)) << shift;
			}
			pixels[i] = scaled;
		}
	}

	private static double difference(int[] a, int[] b) {
		double sum = 0;
		for (int i = 0; i < a.length; i++) {
			for (int shift = 0; shift < 24; shift += 8) {
				sum += Math.abs((a[i] >> shift & 255) - (b[i] >> shift & 255));
			}
		}
		return sum / a.length / 3;
	}

	private static String colour(int[] pixels) {
		long red = 0, green = 0, blue = 0;
		for (int pixel : pixels) {
			red += pixel & 255;
			green += pixel >> 8 & 255;
			blue += pixel >> 16 & 255;
		}
		return "(" + red / pixels.length + ", " + green / pixels.length + ", " + blue / pixels.length + ")";
	}
}
