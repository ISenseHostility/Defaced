package skindeep.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A walled-off place in the world for one test, and the things that a test can do there. Works like the game's own test
 * helper, which isn't the same in any two of the versions this mod is for, and which can't run in a normal game.
 */
public final class Bench {
	/** Far enough apart that mobs don't notice the players in the next one. */
	private static final int APART = 96, FIRST_X = 1600, Y = 20;
	private static final List<Bench> ALL = new ArrayList<>();

	private record Task(long due, Runnable run) {
	}

	private final ServerLevel level;
	private final BlockPos origin;
	private final String name;
	private final int limit;
	private final Runnable test;
	private final List<Task> tasks = new ArrayList<>();
	private final List<Runnable> everyTick = new ArrayList<>();
	private Runnable goal;
	private long tick = -1;
	private boolean done;
	private String problem;

	private Bench(ServerLevel level, BlockPos origin, Object tests, Method method) {
		this.level = level;
		this.origin = origin;
		this.name = tests.getClass().getSimpleName() + "." + method.getName();
		this.limit = method.getAnnotation(Test.class).ticks();
		this.test = () -> {
			try {
				method.invoke(tests, this);
			} catch (InvocationTargetException e) {
				if (e.getCause() instanceof AssertionError failed) {
					throw failed;
				}
				throw new IllegalStateException(e.getCause());
			} catch (IllegalAccessException e) {
				throw new IllegalStateException(e);
			}
		};
	}

	static void start(ServerLevel level, List<Object> tests) {
		ALL.clear();
		String only = System.getProperty("skindeep.only", "");
		for (Object group : tests) {
			for (Method method : group.getClass().getMethods()) {
				if (method.isAnnotationPresent(Test.class) && method.getName().contains(only)) {
					BlockPos origin = new BlockPos(FIRST_X + ALL.size() % 8 * APART, Y, ALL.size() / 8 * APART);
					for (int i = 0; i < 9; i++) {
						level.setChunkForced((origin.getX() >> 4) + i % 3 - 1, (origin.getZ() >> 4) + i / 3 - 1, true);
					}
					ALL.add(new Bench(level, origin, group, method));
				}
			}
		}
	}

	static boolean allDone() {
		return ALL.stream().allMatch(bench -> bench.done);
	}

	/** What went wrong in each test, or null if nothing did. */
	static Map<String, String> results() {
		Map<String, String> results = new TreeMap<>();
		ALL.forEach(bench -> results.put(bench.name, bench.problem));
		return results;
	}

	static void tickAll() {
		if (ALL.stream().allMatch(bench -> bench.tick >= 0 || bench.level.isPositionEntityTicking(bench.origin))) {
			ALL.forEach(Bench::tick);
		}
	}

	private void tick() {
		if (done) {
			return;
		}
		tick++;
		try {
			if (tick == 0) {
				buildWalls();
			} else if (tick == 20) {
				test.run();
			}
			for (Task task : List.copyOf(tasks)) {
				if (task.due <= tick) {
					tasks.remove(task);
					task.run.run();
				}
			}
			everyTick.forEach(Runnable::run);
			if (goal != null && !done) {
				try {
					goal.run();
					succeed();
				} catch (AssertionError notYet) {
					if (tick >= 20 + limit) {
						throw notYet;
					}
				}
			}
			if (!done && tick > 20 + limit) {
				throw new AssertionError("not finished after " + limit + " ticks");
			}
		} catch (Throwable e) {
			done = true;
			problem = String.valueOf(e instanceof AssertionError ? e.getMessage() : e);
			if (!(e instanceof AssertionError)) {
				e.printStackTrace();
			}
		}
	}

	private void buildWalls() {
		BlockPos.betweenClosed(-1, -1, -1, 8, 10, 8).forEach(pos -> {
			if (pos.getX() < 0 || pos.getX() > 7 || pos.getZ() < 0 || pos.getZ() > 7 || pos.getY() < 0 || pos.getY() > 9) {
				setBlock(pos, Blocks.BARRIER);
			}
		});
	}

	// ---- for tests ----

	public ServerLevel getLevel() {
		return level;
	}

	public long getTick() {
		return tick;
	}

	public BlockPos absolutePos(BlockPos pos) {
		return origin.offset(pos);
	}

	public Vec3 absoluteVec(Vec3 at) {
		return Vec3.atLowerCornerOf(origin).add(at);
	}

	public void setBlock(BlockPos pos, Block block) {
		setBlock(pos, block.defaultBlockState());
	}

	public void setBlock(BlockPos pos, BlockState state) {
		level.setBlockAndUpdate(absolutePos(pos), state);
	}

	public void setBlock(int x, int y, int z, Block block) {
		setBlock(new BlockPos(x, y, z), block);
	}

	@SuppressWarnings("unchecked")
	public <T extends BlockEntity> T getBlockEntity(BlockPos pos) {
		return (T) level.getBlockEntity(absolutePos(pos));
	}

	/** Somebody with no connection, who is really in survival mode. The game's own pretend players say they are in creative mode. */
	public ServerPlayer join() {
		var server = level.getServer();
		GameProfile profile = new GameProfile(UUID.randomUUID(), "survivor");
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		//? if neoforge
		/*net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);*/
		// NeoForge expects more of players whose class is exactly the usual one.
		//? if >=1.21 {
		var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false);
		ServerPlayer player = new ServerPlayer(server, level, profile, cookie.clientInformation()) {
		};
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		//?} else {
		/*ServerPlayer player = new ServerPlayer(server, level, profile) {
		};
		server.getPlayerList().placeNewPlayer(connection, player);
		*///?}
		player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		return player;
	}

	public <T extends Entity> T spawn(EntityType<T> type, int x, int y, int z) {
		return spawn(type, new Vec3(x + 0.5, y, z + 0.5));
	}

	public <T extends Entity> T spawn(EntityType<T> type, Vec3 at) {
		T entity = Objects.requireNonNull(Game.create(type, level));
		if (entity instanceof Mob mob) {
			mob.setPersistenceRequired();
		}
		Vec3 pos = absoluteVec(at);
		Game.move(entity, pos.x, pos.y, pos.z, entity.getYRot(), entity.getXRot());
		level.addFreshEntity(entity);
		return entity;
	}

	public <T extends Mob> T spawnWithNoFreeWill(EntityType<T> type, Vec3 at) {
		T mob = spawn(type, at);
		mob.removeFreeWill();
		return mob;
	}

	public void runAfterDelay(int ticks, Runnable run) {
		tasks.add(new Task(tick + ticks, run));
	}

	public void onEachTick(Runnable run) {
		everyTick.add(run);
	}

	public void succeed() {
		done = true;
	}

	/** Tries this every tick until it works. */
	public void succeedWhen(Runnable check) {
		goal = check;
	}

	public void assertTrue(boolean ok, String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}

	public void assertBlockPresent(Block block, BlockPos pos) {
		BlockState state = level.getBlockState(absolutePos(pos));
		assertTrue(state.is(block), "expected " + block + " at " + pos + ", not " + state);
	}

	public <T extends Comparable<T>> void assertBlockProperty(BlockPos pos, Property<T> property, T value) {
		BlockState state = level.getBlockState(absolutePos(pos));
		assertTrue(state.hasProperty(property) && state.getValue(property).equals(value), "expected " + property.getName() + "=" + value + " at " + pos + ", not " + state);
	}

	public void assertItemEntityPresent(Item item, BlockPos pos, double range) {
		assertTrue(!level.getEntitiesOfClass(ItemEntity.class, new AABB(absolutePos(pos)).inflate(range), e -> e.getItem().is(item)).isEmpty(), "expected " + item + " near " + pos);
	}
}
