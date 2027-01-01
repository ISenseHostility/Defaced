package defaced.test;

import defaced.ClientFaces;
import defaced.FaceType;
import defaced.Faces;
import defaced.HeldFace;
import defaced.ModContent;
import defaced.furnace.FaceFurnace;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.entity.EntityTypeTest;

/** Peels and sticks the first five block faces, uses them, and checks what a player would notice. WorkshopDemo has the rest. */
public class BlockDemo extends Script {
	private static final String NORMAL_WORLD = "defaced-normal";
	private static final int WALL_Z = 9;
	private static final List<FaceType> FACES = List.of(FaceType.FURNACE, FaceType.GLASS, FaceType.SLIME, FaceType.ICE, FaceType.MAGMA);

	public BlockDemo() {
		super("blocks");
	}

	@Override
	protected void script() {
		openFlatWorld();
		after(1, () -> onServer(level -> {
			fill(level, -6, GROUND, WALL_Z, 6, GROUND + 3, WALL_Z, Blocks.DIRT);
			for (FaceType type : FACES) {
				level.setBlockAndUpdate(source(type), type.sourceState());
			}
		}));

		// 1. Peel all five blocks and stick their faces on a dirt wall, by actually right-clicking.
		after(5, () -> stand(0.5, GROUND, 3.2, 0, 8));
		shoot("1-before");
		for (FaceType type : FACES) {
			after(2, () -> {
				stand(source(type).getX() + 0.5, GROUND, 5.5, 0, 0);
				hold(new ItemStack(ModContent.PEELER));
			});
			after(5, () -> click(source(type), Direction.NORTH));
			after(5, () -> {
				check(client.level.getBlockState(source(type)).is(ModContent.BLANK_BLOCK), type + " block goes blank");
				check(HeldFace.block(client.player.getMainHandItem()) == type, type + " face is on the Peeler");
				click(target(type), Direction.NORTH);
			});
			when(type + " face to be on the wall", 40, () -> ClientFaces.get(client.level, target(type), Direction.NORTH) == type, () -> { });
		}

		// 2. Use the furnace that is now in the dirt wall.
		after(2, () -> hold(ItemStack.EMPTY));
		after(5, () -> stand(target(FaceType.FURNACE).getX() + 0.5, GROUND, 6.5, 0, 0));
		after(5, () -> click(target(FaceType.FURNACE), Direction.NORTH));
		after(5, () -> {
			check(client.screen instanceof FurnaceScreen, "right-clicking the furnace face opens a furnace");
			onServer(level -> {
				var furnace = (FaceFurnace) Faces.getStuck(level, target(FaceType.FURNACE), Direction.NORTH).container();
				furnace.setItem(0, new ItemStack(Items.RAW_IRON, 16));
				furnace.setItem(1, new ItemStack(Items.COAL, 4));
			});
		});
		after(110, () -> { });
		shoot("2-furnace-screen");
		after(1, () -> client.player.closeContainer());
		after(5, () -> {
			stand(0.5, GROUND, 3.2, 0, 8);
			hold(new ItemStack(ModContent.PEELER));
		});
		shoot("3-after");

		// 3. The one-way window.
		after(1, () -> onServer(this::buildWindowRoom));
		after(5, () -> {
			stand(30.5, GROUND, 1.8, 0, 2);
			hold(ItemStack.EMPTY);
		});
		after(40, () -> { });
		shoot("4-window-inside");
		after(1, () -> stand(30.5, GROUND, 11.5, 180, 2));
		shoot("5-window-outside");
		after(1, () -> stand(26.5, GROUND, 9.5, 215, 5));
		shoot("6-window-outside-angle");

		// 4. How it feels to walk on: this is worked out on the client, so it has to be tested there.
		double[] seen = new double[4];
		after(1, () -> {
			onServer(level -> {
				fill(level, 60, GROUND, 0, 90, GROUND, 6, Blocks.STONE);
				Faces.stick(level, new BlockPos(61, GROUND, 1), Direction.UP, FaceType.SLIME);
				for (int x = 60; x <= 90; x++) {
					Faces.stick(level, new BlockPos(x, GROUND, 5), Direction.UP, FaceType.ICE);
				}
				fill(level, 84, GROUND, 8, 88, GROUND, 12, Blocks.STONE);
				BlockPos.betweenClosed(84, GROUND, 8, 88, GROUND, 12).forEach(pos -> Faces.stick(level, pos.immutable(), Direction.UP, FaceType.ICE));
				Entity boat = Game.create(/*? if >=26 {*//*EntityType.OAK_BOAT*//*?} else {*/EntityType.BOAT/*?}*/, level);
				Game.move(boat, 86.5, GROUND + 1, 10.5, 0, 0);
				level.addFreshEntity(boat);
				serverPlayer().setGameMode(GameType.SURVIVAL);
			});
			stand(61.5, GROUND + 1, 1.5, 0, 0);
		});
		after(40, () -> stand(61.5, GROUND + 13, 1.5, 0, 60));
		for (int i = 0; i < 70; i++) {
			after(0, () -> seen[0] = Math.max(seen[0], client.player.getDeltaMovement().y));
		}
		after(1, () -> {
			check(seen[0] > 0.8, "falling 12 blocks onto a slime face bounces the player (speed up " + seen[0] + ")");
			check(serverPlayer().getHealth() == serverPlayer().getMaxHealth(), "and does no damage");
			stand(62.5, GROUND + 1, 5.5, 0, 0);
		});
		after(20, () -> {
			seen[1] = client.player.getX();
			client.player.setDeltaMovement(0.6, 0, 0);
		});
		after(40, () -> {
			seen[1] = client.player.getX() - seen[1];
			stand(62.5, GROUND + 1, 3.5, 0, 0);
		});
		after(20, () -> {
			seen[2] = client.player.getX();
			client.player.setDeltaMovement(0.6, 0, 0);
		});
		after(40, () -> {
			seen[2] = client.player.getX() - seen[2];
			check(seen[1] > seen[2] * 3, String.format("the player slides further on ice faces: %.1f blocks, against %.1f on stone", seen[1], seen[2]));
			// Whoever steers a boat works out how it slides.
			List<Float> friction = new ArrayList<>();
			client.level.entitiesForRendering().forEach(entity -> {
				if (entity instanceof net.minecraft.world.entity.vehicle.Boat boat) {
					friction.add(boat.getGroundFriction());
				}
			});
			check(friction.size() == 1 && friction.get(0) > 0.9F, "a boat slides on ice faces as well: " + friction);
			stand(63.5, GROUND + 13, 3.5, 0, 0);
		});
		after(60, () -> {
			check(serverPlayer().getHealth() < serverPlayer().getMaxHealth(), "falling 12 blocks onto bare stone still hurts");
			onServer(level -> serverPlayer().setGameMode(GameType.CREATIVE));
		});

		// 5. The items.
		after(1, () -> onServer(level -> {
			var inventory = serverPlayer().getInventory();
			inventory.clearContent();
			inventory.setItem(0, new ItemStack(ModContent.PEELER));
			for (FaceType type : FACES) {
				ItemStack loaded = new ItemStack(ModContent.PEELER);
				HeldFace.set(loaded, type);
				inventory.setItem(1 + type.ordinal(), loaded);
				inventory.setItem(9 + type.ordinal(), ModContent.looseFace(type));
			}
			serverPlayer().setGameMode(GameType.SURVIVAL);
			Game.teleport(serverPlayer(), level, 0.5, GROUND, 3.2, 0, 8);
		}));
		after(10, () -> client.setScreen(new InventoryScreen(client.player)));
		shoot("7-items");
		after(1, () -> {
			client.setScreen(null);
			Game.select(client.player, 1);
		});
		shoot("8-loaded-peeler");

		// 6. Off to the Nether and back.
		after(1, () -> onServer(level -> {
			ServerLevel nether = level.getServer().getLevel(Level.NETHER);
			nether.setBlockAndUpdate(new BlockPos(0, 99, 3), Blocks.STONE.defaultBlockState());
			Game.teleport(serverPlayer(), nether, 0.5, 100, 3.5, 0, 0);
		}));
		when("Nether", 600, () -> client.level.dimension() == Level.NETHER, () -> { });
		after(20, () -> {
			check(ClientFaces.at(target(FaceType.ICE)).isEmpty(), "overworld faces don't follow the player to the Nether");
			stand(0.5, GROUND, 3.2, 0, 8);
		});
		when("Overworld", 600, () -> client.level.dimension() == Level.OVERWORLD, () -> { });
		after(40, () -> check(ClientFaces.get(client.level, target(FaceType.ICE), Direction.NORTH) == FaceType.ICE, "and are back on returning"));

		// 7. Save, quit, come back.
		after(5, () -> {
			leaveWorld();
			check(ClientFaces.at(target(FaceType.ICE)).isEmpty(), "faces are forgotten on leaving the world");
		});
		after(20, () -> reopenWorld());
		when("world again", 2400, this::inWorld, () -> { });
		after(60, () -> {
			for (FaceType type : FACES) {
				check(ClientFaces.get(client.level, target(type), Direction.NORTH) == type, type + " face is still there after reloading");
			}
			onServer(level -> {
				var furnace = (FaceFurnace) Faces.getStuck(level, target(FaceType.FURNACE), Direction.NORTH).container();
				check(furnace.getItem(2).is(Items.IRON_INGOT), "the furnace face kept its " + furnace.getItem(2));
				check(furnace.isActive(), "and is still burning");
			});
		});
		shoot("9-reloaded");

		// 8. An ordinary world, because flat ones skip most of terrain generation.
		after(1, () -> {
			leaveWorld();
		});
		after(20, () -> Game.createWorld(client, NORMAL_WORLD, false));
		when("ordinary world", 2400, this::inWorld, () -> { });
		shoot("10-ordinary-world");
		after(1, () -> {
			check(inWorld(), "an ordinary world generates");
			onServer(this::countSpawns);
			finish();
		});
	}

	/**
	 * Runs vanilla's own monster spawning at midnight and counts what turns up. About 1 monster in 50 should be a Blank, so
	 * it takes several hundred for seeing none to mean that something is wrong.
	 */
	private void countSpawns(ServerLevel level) {
		Game.setTime(level, 18000);
		level.updateSkyBrightness();
		Map<String, Integer> counts = new TreeMap<>();
		ChunkPos middle = serverPlayer().chunkPosition();
		for (int round = 0, seen = 0; round < 2000 && seen < 700; round++) {
			ChunkPos.rangeClosed(middle, 4).forEach(pos -> {
				LevelChunk chunk = level.getChunkSource().getChunkNow(pos./*? if >=26 {*//*x(), pos.z()*//*?} else {*/x, pos.z/*?}*/);
				if (chunk != null) {
					NaturalSpawner.spawnCategoryForChunk(MobCategory.MONSTER, level, chunk, (type, /*? if >=26.4 {*//*in, *//*?}*/at, access) -> true, (mob, access) -> { });
				}
			});
			for (Monster monster : level.getEntities(EntityTypeTest.forClass(Monster.class), any -> true)) {
				counts.merge(monster.getType().toShortString(), 1, Integer::sum);
				seen++;
				monster.discard();
			}
		}
		check(counts.getOrDefault("the_blank", 0) > 0, "Blanks spawn naturally: " + counts);
	}

	private static BlockPos source(FaceType type) {
		return new BlockPos(type.ordinal() * 2 - 4, GROUND, WALL_Z - 1);
	}

	private static BlockPos target(FaceType type) {
		return new BlockPos(type.ordinal() * 2 - 4, GROUND + 2, WALL_Z);
	}

	/** A small stone brick room whose south wall has glass faces on the inside only. */
	private void buildWindowRoom(ServerLevel level) {
		fill(level, 27, GROUND, 0, 33, GROUND + 4, 6, Blocks.STONE_BRICKS);
		fill(level, 28, GROUND, 1, 32, GROUND + 3, 5, Blocks.AIR);
		level.setBlockAndUpdate(new BlockPos(29, GROUND + 4, 4), Blocks.SEA_LANTERN.defaultBlockState());
		level.setBlockAndUpdate(new BlockPos(31, GROUND + 4, 4), Blocks.SEA_LANTERN.defaultBlockState());
		for (int x = 29; x <= 31; x++) {
			for (int y = GROUND + 1; y <= GROUND + 2; y++) {
				check(Faces.stick(level, new BlockPos(x, y, 6), Direction.NORTH, FaceType.GLASS), "glass face sticks at " + x + "," + y);
			}
		}
		for (int x = 24; x < 38; x++) {
			level.setBlockAndUpdate(new BlockPos(x, GROUND, 13 + x % 3), (x % 2 == 0 ? Blocks.POPPY : Blocks.CORNFLOWER).defaultBlockState());
		}
		fill(level, 27, GROUND, 18, 27, GROUND + 4, 18, Blocks.OAK_LOG);
		fill(level, 25, GROUND + 3, 16, 29, GROUND + 5, 20, Blocks.OAK_LEAVES);
		for (int i = 0; i < 3; i++) {
			Mob cow = Game.create(EntityType.COW, level);
			Game.move(cow, 29.5 + i * 1.6, GROUND, 10.5 + i, 160 + i * 40, 0);
			cow.setNoAi(true);
			level.addFreshEntity(cow);
		}
	}
}
