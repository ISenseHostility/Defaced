package defaced.test;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import defaced.loader.Mods;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;

/** Plays the game in the real client from a list of steps, checks things and takes screenshots. */
public abstract class Script {
	protected static final int GROUND = -60;
	private static final Queue<String> ERRORS = new ConcurrentLinkedQueue<>();

	private record Step(BooleanSupplier ready, int timeout, String name, Runnable run) {
	}

	private final String name;
	private final String world;
	protected final Minecraft client = Minecraft.getInstance();
	private final Queue<Step> steps = new ArrayDeque<>();
	private int waited;
	private int failures;

	protected Script(String name) {
		this.name = name;
		this.world = "defaced-" + name;
	}

	protected abstract void script();

	private static Script named(String name) {
		return switch (name) {
			case "tests" -> new ServerTests();
			case "blocks" -> new BlockDemo();
			case "mobs" -> new MobDemo();
			case "blank" -> new BlankDemo();
			case "saving" -> new SavingDemo();
			case "drawing" -> new DrawingDemo();
			case "workshop" -> new WorkshopDemo();
			case "shaders" -> new ShadersDemo();
			case "host" -> new HostDemo();
			case "guest" -> new GuestDemo();
			case "upgrade" -> new UpgradeDemo();
			case "speed" -> new SpeedDemo();
			case "visitor" -> new VisitorDemo();
			case "company" -> new CompanyDemo();
			case "claims" -> new ClaimsDemo();
			default -> throw new IllegalArgumentException("no script called " + name);
		};
	}

	private static Script playing;

	static void tickPlaying() {
		if (playing == null) {
			String name = System.getProperty("defaced.demo");
			playing = named(name);
			watchLog();
			System.out.println("[DEMO] playing " + name + ", Sodium: " + Mods.isInstalled("sodium"));
			playing.script();
		}
		playing.tick();
	}

	private void tick() {
		//? if >=26
		/*keepLooking();*/
		Step step = steps.peek();
		if (step == null) {
			return;
		}
		if (step.ready.getAsBoolean()) {
			steps.poll();
			waited = 0;
			step.run.run();
		} else if (++waited > step.timeout) {
			steps.poll();
			waited = 0;
			check(false, "timed out: " + step.name + ", on screen: " + (client.screen == null ? "nothing" : client.screen.getClass().getSimpleName() + ", " + client.screen.getTitle().getString()) + lookingAt());
			step.run.run();
		}
	}

	// ---- tiny scripting language ----

	protected void when(String name, int timeout, BooleanSupplier ready, Runnable run) {
		steps.add(new Step(ready, timeout, name, run));
	}

	protected void after(int ticks, Runnable run) {
		// On a busy computer the server can fall behind, so this waits for both.
		int[] waited = {0}, from = {-1};
		when("wait", ticks + 200, () -> {
			var server = client.getSingleplayerServer();
			if (server != null && from[0] < 0) {
				from[0] = server.getTickCount();
			}
			return waited[0]++ >= ticks && (server == null || client.isPaused() || server.getTickCount() - from[0] >= ticks || waited[0] > ticks + 150);
		}, run);
	}

	private String lookingAt() {
		if (client.player == null || client.hitResult == null) {
			return "";
		}
		String at = client.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit ? hit.getEntity().toString() : client.hitResult.getType().toString();
		return ", looking at " + at + " from " + client.player.position() + " and " + client.player.getXRot() + " down";
	}

	protected void check(boolean ok, String what) {
		failures += ok ? 0 : 1;
		System.out.println("[DEMO] " + (ok ? "PASS " : "FAIL ") + what);
	}

	protected void onServer(Consumer<ServerLevel> work) {
		var server = client.getSingleplayerServer();
		server.submit(() -> work.accept(server.overworld())).join();
	}

	protected ServerPlayer serverPlayer() {
		return client.getSingleplayerServer().getPlayerList().getPlayer(client.player.getUUID());
	}

	protected void stand(double x, double y, double z, float yaw, float pitch) {
		onServer(level -> Game.teleport(serverPlayer(), level, x, y, z, yaw, pitch));
	}

	protected void hold(ItemStack stack) {
		onServer(level -> serverPlayer().setItemInHand(InteractionHand.MAIN_HAND, stack));
	}

	protected void click(BlockPos pos, Direction side) {
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(side, 0.5), side, pos, false);
		client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
	}

	protected void shoot(String name) {
		when("chunks for " + name, 400, () -> Game.hasDrawnEverything(client), () -> { });
		after(30, () -> Screenshot.grab(client.gameDirectory, name + ".png", client.getMainRenderTarget()/*? if >=26 {*//*, 1*//*?}*/, message -> { }));
		waitForPicture();
	}

	/** The colour in the middle of the screen, averaged over a few pixels. Hide the HUD first, or this is the crosshair. */
	protected Vec3 middleOfScreen() {
		Vec3[] sum = {Vec3.ZERO};
		look(image -> {
			for (int x = -4; x <= 4; x++) {
				for (int y = -4; y <= 4; y++) {
					int abgr = Game.pixel(image, image.getWidth() / 2 + x, image.getHeight() / 2 + y);
					sum[0] = sum[0].add(abgr & 255, abgr >> 8 & 255, abgr >> 16 & 255);
				}
			}
		});
		return sum[0].scale(1 / 81.0);
	}

	//? if >=26 {
	/*/^* What was on screen a moment ago. The newest versions only hand it over once the graphics card is done with it. ^/
	private NativeImage seen;
	private int asked, answered;

	private void keepLooking() {
		if (client.level != null && watchesTheScreen() && asked == answered) {
			asked++;
			Screenshot.takeScreenshot(client.getMainRenderTarget(), image -> {
				if (seen != null) {
					seen.close();
				}
				seen = image;
				answered++;
			});
		}
	}
	*///?}

	/** Waits until {@link #look} shows nothing older than this. */
	protected void waitForPicture() {
		//? if >=26 {
		/*int[] from = {-1};
		when("a new picture", 600, () -> {
			from[0] = from[0] < 0 ? asked : from[0];
			return !watchesTheScreen() || answered > from[0];
		}, () -> { });
		*///?}
	}

	/** Must be true for scripts that ask what is on screen. */
	protected boolean watchesTheScreen() {
		return false;
	}

	protected void look(Consumer<NativeImage> at) {
		//? if >=26 {
		/*at.accept(Objects.requireNonNull(seen));
		*///?} else {
		try (NativeImage image = Screenshot.takeScreenshot(client.getMainRenderTarget())) {
			at.accept(image);
		}
		//?}
	}

	/** Puts the player's eyes at one point, looking at another. */
	protected void stare(Vec3 eyes, Vec3 at) {
		Vec3 way = at.subtract(eyes);
		float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z)), pitch = (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance()));
		stand(eyes.x, eyes.y - client.player.getEyeHeight(), eyes.z, yaw, pitch);
	}

	protected static void fill(ServerLevel level, int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
		BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2).forEach(p -> level.setBlockAndUpdate(p.immutable(), block.defaultBlockState()));
	}

	// ---- two games playing together ----

	private static Path signal(String word) {
		return Path.of(System.getProperty("defaced.signals", "../signals"), word);
	}

	/** Clears what was said in earlier games. */
	protected void forgetSignals() {
		after(0, () -> {
			File[] old = signal("").toFile().listFiles(File::isFile);
			for (File word : old == null ? new File[0] : old) {
				word.delete();
			}
		});
	}

	/** Tells the other game that this one has got this far. */
	protected void say(String word) {
		after(0, () -> {
			try {
				Files.createDirectories(signal(word).getParent());
				Files.writeString(signal(word), "");
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
	}

	/** Waits until the other game has said this. */
	protected void hear(String word) {
		when("the other player: " + word, 3000, () -> heard(word), () -> { });
	}

	protected static boolean heard(String word) {
		return Files.exists(signal(word));
	}

	// ---- playing on a server that tools/servertest.py runs ----

	private int questions;

	protected void connect(String address) {
		Game.connect(client, address);
	}

	/** Has the server run a command, or anything else that servertest.py understands, and waits for what it says. */
	protected void ask(String command, Consumer<String> answer) {
		String name = client.getUser().getName() + "-" + questions++;
		after(0, () -> {
			try {
				// Renamed when it is complete, so that nobody reads half of it.
				Files.writeString(signal(name + ".part"), command);
				Files.move(signal(name + ".part"), signal(name + ".ask"));
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
		when("the server to answer: " + command, 9000, () -> heard(name + ".answer"), () -> {
			try {
				answer.accept(Files.readString(signal(name + ".answer")));
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
	}

	/** A command that is only there to set something up. What it says is printed, for when things go wrong. */
	protected void tell(String command) {
		ask(command, answer -> System.out.println("[DEMO] SEE  /" + command + ": " + answer));
	}

	/** Repeats a command until it works. */
	protected void until(String command, String pattern) {
		ask("until " + pattern.replace(' ', '_') + " " + command, answer -> System.out.println("[DEMO] SEE  /" + command + ": " + answer));
	}

	/** Checks something on the server, which may need a moment to get there. */
	protected void expect(String command, String pattern, String what) {
		ask("until " + pattern.replace(' ', '_') + " " + command, answer -> check(Pattern.compile(pattern).matcher(answer).find(), what + " (" + answer.substring(0, Math.min(answer.length(), 160)) + ")"));
	}

	// ---- parts every script needs ----

	/** Waits for the game to start, and picks settings that suit a script. */
	protected void openTitleScreen() {
		// On a first launch this may be the accessibility welcome screen rather than the title.
		when("first screen", 2400, () -> client.screen != null && client.getOverlay() == null, () -> {
			client.options.pauseOnLostFocus = false;
			client.options.tutorialStep = TutorialSteps.NONE;
			client.options.renderDistance().set(6);
			client.options.guiScale().set(3);
			// Newer versions fade in everything that comes into view.
			//? if >=26
			/*client.options.chunkSectionFadeInTime().set(0.0);*/
			client./*? if >=26 {*//*resizeGui*//*?} else {*/resizeDisplay/*?}*/();
			client.setScreen(new TitleScreen());
		});
		when("title screen", 100, () -> client.screen instanceof TitleScreen, () -> { });
	}

	/** Gets from the first screen into a new flat world. */
	protected void openFlatWorld() {
		openTitleScreen();
		after(0, () -> Game.createWorld(client, world, true));
		when("world", 2400, this::inWorld, () -> onServer(level -> {
			Game.stopTheWorld(level);
			Game.setTime(level, 3000);
			// Flat worlds are full of slimes, and some will have spawned already.
			level.getEntities(EntityTypeTest.forClass(Mob.class), any -> true).forEach(Mob::discard);
		}));
	}

	protected void leaveWorld() {
		Game.leaveWorld(client);
	}

	protected void reopenWorld() {
		Game.openWorld(client, world);
	}

	protected boolean inWorld() {
		return client.level != null && client.player != null && client.screen == null && client.getOverlay() == null && Game.takesOrders(client);
	}

	/** This mod's own classes and what it adds to the game's, but not these scripts, which are in the way whenever they open a world. */
	private static final Pattern OURS = Pattern.compile("defaced(?!\\.test\\.)[.$]");

	/** Collects errors the game logs instead of crashing, if this mod is anywhere in them. */
	private static void watchLog() {
		AbstractAppender appender = new AbstractAppender("defaced-demo", null, null, true) {
			@Override
			public void append(LogEvent event) {
				if (event.getLevel().isMoreSpecificThan(org.apache.logging.log4j.Level.WARN) && event.getThrown() != null) {
					StringWriter trace = new StringWriter();
					event.getThrown().printStackTrace(new PrintWriter(trace));
					if (OURS.matcher(trace.toString()).find()) {
						ERRORS.add(event.getMessage().getFormattedMessage());
					}
				}
			}
		};
		appender.start();
		((Logger) LogManager.getRootLogger()).addAppender(appender);
	}

	protected void finish() {
		check(ERRORS.isEmpty(), "the game logged no errors from this mod" + (ERRORS.isEmpty() ? "" : ", but " + ERRORS.size() + ", such as: " + ERRORS.peek()));
		System.out.println("[DEMO] finished with " + failures + " failures");
		client.stop();
	}

	/** Looks at something every tick for a while. */
	protected void watch(int ticks, Runnable look) {
		for (int i = 0; i < ticks; i++) {
			after(0, look);
		}
	}

	protected Mob spawn(EntityType<?> type, double x, double z, float yaw, boolean statue) {
		var level = client.getSingleplayerServer().overworld();
		Mob mob = (Mob) Game.create(type, level);
		Game.move(mob, x, GROUND, z, yaw, 0);
		mob.setYBodyRot(yaw);
		mob.setYHeadRot(yaw);
		mob.setNoAi(statue);
		mob.setPersistenceRequired();
		level.addFreshEntity(mob);
		return mob;
	}

	protected void wear(ItemStack face) {
		onServer(level -> serverPlayer().setItemSlot(EquipmentSlot.HEAD, face));
	}

	/** Aims at a mob and presses the right mouse button. */
	protected void click(int id) {
		Vec3 middle = Objects.requireNonNull(client.level.getEntity(id), "mob is gone").getBoundingBox().getCenter();
		client.player.lookAt(EntityAnchorArgument.Anchor.EYES, middle);
		KeyMapping.click(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_RIGHT));
	}

	/** Right-clicks the air, to put on the face in hand. */
	protected void lookUpAndClick() {
		client.player.setXRot(-90);
		KeyMapping.click(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_RIGHT));
	}
}
