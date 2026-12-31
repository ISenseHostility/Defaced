package defaced.test;

import defaced.ClientFaces;
import defaced.FaceSync;
import defaced.FaceType;
import defaced.Faces;
import defaced.HeldFace;
import defaced.ModContent;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Peels, sticks and uses the crafting table, barrel, jack o'lantern, redstone, TNT and honey faces. */
public class WorkshopDemo extends Script {
	private static final int WALL_Z = 9;
	private static final List<FaceType> FACES = List.of(FaceType.CRAFTING_TABLE, FaceType.BARREL, FaceType.JACK_O_LANTERN, FaceType.REDSTONE, FaceType.TNT, FaceType.HONEY);
	/** The wall between two dark rooms. */
	private static final BlockPos LANTERN = new BlockPos(64, GROUND + 2, 5);
	private static final BlockPos SWITCH = new BlockPos(24, GROUND, 9);
	private static final BlockPos SMELTER = new BlockPos(84, GROUND + 1, 9);
	private static final BlockPos BOMB = new BlockPos(44, GROUND + 1, 9);

	public WorkshopDemo() {
		super("workshop");
	}

	@Override
	protected void script() {
		openFlatWorld();
		after(80, () -> onServer(level -> {
			fill(level, -7, GROUND, WALL_Z, 7, GROUND + 3, WALL_Z, Blocks.STONE_BRICKS);
			for (FaceType type : FACES) {
				level.setBlockAndUpdate(source(type), type.sourceState());
			}
		}));

		// 1. Peel all six and stick them on the wall.
		after(5, () -> stand(0.5, GROUND, 2.2, 0, 8));
		shoot("w1-before");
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
			after(5, () -> check(ClientFaces.get(client.level, target(type), Direction.NORTH) == type, type + " face is on the wall"));
		}
		after(2, () -> {
			stand(0.5, GROUND, 2.2, 0, 8);
			hold(ItemStack.EMPTY);
		});
		shoot("w2-after");

		// 2. Craft at the wall.
		after(1, () -> stand(target(FaceType.CRAFTING_TABLE).getX() + 0.5, GROUND, 6.5, 0, 0));
		after(5, () -> click(target(FaceType.CRAFTING_TABLE), Direction.NORTH));
		after(5, () -> {
			check(client.screen instanceof CraftingScreen, "the crafting table face opens a crafting grid");
			onServer(level -> {
				for (int slot : new int[] {1, 2, 3, 5, 8}) {
					serverPlayer().containerMenu.getSlot(slot).set(new ItemStack(slot < 4 ? Items.IRON_INGOT : Items.STICK));
				}
			});
		});
		after(10, () -> check(client.player.containerMenu.getSlot(0).getItem().is(Items.IRON_PICKAXE), "and makes " + client.player.containerMenu.getSlot(0).getItem()));
		shoot("w3-crafting");
		after(1, () -> client.player.closeContainer());

		// 3. Hide something in the wall.
		after(5, () -> stand(target(FaceType.BARREL).getX() + 0.5, GROUND, 6.5, 0, 0));
		after(5, () -> click(target(FaceType.BARREL), Direction.NORTH));
		after(5, () -> {
			check(client.screen instanceof ContainerScreen, "the barrel face opens a barrel");
			check(lidOpen(), "and its lid is open");
			onServer(level -> {
				Container barrel = (Container) Faces.getStuck(level, target(FaceType.BARREL), Direction.NORTH).container();
				barrel.setItem(4, new ItemStack(Items.DIAMOND, 12));
				barrel.setItem(22, new ItemStack(Items.GOLDEN_APPLE, 3));
			});
		});
		after(5, () -> check(client.player.containerMenu.getSlot(4).getItem().is(Items.DIAMOND), "what is inside shows up on screen"));
		after(1, () -> Game.hideGui(client, true));
		shoot("w4-barrel");
		after(1, () -> {
			Game.hideGui(client, false);
			client.player.closeContainer();
		});
		after(5, () -> check(!lidOpen(), "the lid closes again"));

		// 4. One lantern face between two dark rooms.
		after(1, () -> onServer(level -> {
			fill(level, 58, GROUND, 0, 70, GROUND + 5, 10, Blocks.STONE_BRICKS);
			fill(level, 59, GROUND, 1, 69, GROUND + 4, 4, Blocks.AIR);
			fill(level, 59, GROUND, 6, 69, GROUND + 4, 9, Blocks.AIR);
			fill(level, 61, GROUND, 4, 61, GROUND + 1, 4, Blocks.OAK_LOG);
			Faces.stick(level, LANTERN, Direction.NORTH, FaceType.JACK_O_LANTERN);
		}));
		after(20, () -> {
			stand(66.8, GROUND, 1.5, 48, 5);
			checkLantern("");
		});
		shoot("w5-lantern-side");
		after(1, () -> stand(66.8, GROUND, 9.2, 132, 5));
		shoot("w6-other-side");

		// A chunk and the faces in it arrive at the same time, but the chunk's light then has to wait. Here that is the light from
		// before there was a lantern.
		var chunk = new net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket[1];
		BlockPos late = LANTERN.above(5);
		after(1, () -> onServer(level -> chunk[0] = new net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket(level.getChunkAt(late), level.getLightEngine(), null, null)));
		after(1, () -> {
			client.getConnection().handleLevelChunkWithLight(chunk[0]);
			defaced.client.DefacedClient.receive(FaceSync.ofBlocks(List.of(new FaceSync.BlockFaces(late, List.of(new FaceSync.Side(Direction.UP, FaceType.JACK_O_LANTERN, false))))));
		});
		when("the late light", 200, () -> light(late.above()) == 14, () -> { });
		after(20, () -> {
			check(light(late.above()) == 14, "a lantern face still gives light when its chunk's own light comes later: " + light(late.above()));
			defaced.client.DefacedClient.receive(FaceSync.ofBlocks(List.of(new FaceSync.BlockFaces(late, List.of()))));
			// The other faces in this chunk were forgotten along with it.
			onServer(level -> Faces.sendChunk(serverPlayer(), level.getChunkAt(late)));
		});

		// 5. Power out of one side of an ordinary block.
		after(1, () -> onServer(level -> {
			fill(level, 20, GROUND, 9, 28, GROUND + 3, 9, Blocks.STONE_BRICKS);
			level.setBlockAndUpdate(SWITCH.north(), Blocks.REDSTONE_LAMP.defaultBlockState());
			level.setBlockAndUpdate(SWITCH.north().west(2), Blocks.REDSTONE_LAMP.defaultBlockState());
			level.setBlockAndUpdate(SWITCH.north().east(2), Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH));
			level.setBlockAndUpdate(SWITCH.north().east(2).above(), Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH).setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
			Faces.stick(level, SWITCH, Direction.NORTH, FaceType.REDSTONE);
			Faces.stick(level, SWITCH.east(2), Direction.NORTH, FaceType.REDSTONE);
			Game.teleport(serverPlayer(), level, 24.5, GROUND, 3.5, 0, 5);
		}));
		after(10, () -> {
			check(lit(SWITCH.north()), "a redstone face lights the lamp in front of it");
			check(!lit(SWITCH.north().west(2)), "and not the one two blocks along");
			check(client.level.getBlockState(SWITCH.north().east(2)).getValue(DoorBlock.OPEN), "and opens an iron door");
		});
		shoot("w7-redstone");

		// 6. TNT.
		int[] blocks = new int[2];
		after(1, () -> {
			onServer(level -> {
				fill(level, 40, GROUND, 9, 48, GROUND + 4, 9, Blocks.STONE_BRICKS);
				Faces.stick(level, BOMB, Direction.NORTH, FaceType.TNT);
				blocks[0] = countBricks(level);
			});
			stand(44.5, GROUND, 6, 0, 0);
			hold(new ItemStack(Items.FLINT_AND_STEEL));
		});
		after(10, () -> click(BOMB, Direction.NORTH));
		after(5, () -> {
			check(ClientFaces.get(client.level, BOMB, Direction.NORTH) == null, "flint and steel takes the TNT face off the wall");
			boolean burning = false;
			for (var entity : client.level.entitiesForRendering()) {
				burning |= entity instanceof PrimedTnt;
			}
			check(burning, "and it stands there burning");
			stand(44.5, GROUND, -4, 0, 0);
		});
		shoot("w8-lit");
		after(90, () -> onServer(level -> {
			blocks[1] = countBricks(level);
			check(blocks[1] < blocks[0], "it blew " + (blocks[0] - blocks[1]) + " blocks out of the wall");
		}));
		shoot("w9-hole");

		// 7. Honey is worked out on the client, so it has to be tested there.
		double[] seen = new double[4];
		after(1, () -> {
			onServer(level -> {
				fill(level, 80, GROUND, 0, 110, GROUND, 6, Blocks.STONE);
				for (int x = 80; x <= 110; x++) {
					Faces.stick(level, new BlockPos(x, GROUND, 5), Direction.UP, FaceType.HONEY);
				}
				serverPlayer().setGameMode(GameType.SURVIVAL);
			});
			hold(ItemStack.EMPTY);
		});
		for (int i = 0; i < 2; i++) {
			int lane = i;
			double z = lane == 0 ? 5.5 : 1.5;
			after(1, () -> stand(82.5, GROUND + 1, z, 0, 0));
			after(30, () -> client.player.jumpFromGround());
			watch(20, () -> seen[lane] = Math.max(seen[lane], client.player.getY() - GROUND - 1));
			after(1, () -> {
				seen[lane + 2] = client.player.getX();
				client.player.setDeltaMovement(0.6, 0, 0);
			});
			after(40, () -> seen[lane + 2] = client.player.getX() - seen[lane + 2]);
		}
		after(1, () -> {
			check(seen[0] > 0 && seen[0] < 0.6 && seen[1] > 1.1, String.format("a jump from honey faces gets %.2f blocks high, against %.2f from stone", seen[0], seen[1]));
			check(seen[2] < seen[3] * 0.8, String.format("and a push %.2f blocks far, against %.2f", seen[2], seen[3]));
		});

		// 8. Hoppers around an ordinary wall.
		after(1, () -> onServer(level -> {
			fill(level, 80, GROUND, 9, 88, GROUND + 3, 9, Blocks.STONE_BRICKS);
			var hopper = Blocks.HOPPER.defaultBlockState();
			level.setBlockAndUpdate(SMELTER.above(), hopper);
			level.setBlockAndUpdate(SMELTER.east(), hopper.setValue(HopperBlock.FACING, Direction.WEST));
			level.setBlockAndUpdate(SMELTER.below(), hopper);
			Faces.stick(level, SMELTER, Direction.NORTH, FaceType.FURNACE);
			((Container) level.getBlockEntity(SMELTER.above())).setItem(0, new ItemStack(Items.RAW_IRON, 1));
			((Container) level.getBlockEntity(SMELTER.east())).setItem(0, new ItemStack(Items.COAL, 1));
			Game.teleport(serverPlayer(), level, 84.5, GROUND, 6, 0, 10);
		}));
		when("the fire", 400, () -> ClientFaces.at(SMELTER).stream().anyMatch(FaceSync.Side::active), () -> { });
		after(10, () -> check(ClientFaces.at(SMELTER).stream().anyMatch(FaceSync.Side::active), "hoppers light a furnace face"));
		shoot("w12-hoppers");
		int[] ingots = {0};
		when("the ingot", 1200, () -> {
			onServer(level -> ingots[0] = ((Container) level.getBlockEntity(SMELTER.below())).countItem(Items.IRON_INGOT));
			return ingots[0] > 0;
		}, () -> check(ingots[0] == 1, "and take out what it made"));

		// 9. The items.
		after(1, () -> onServer(level -> {
			var inventory = serverPlayer().getInventory();
			inventory.clearContent();
			for (FaceType type : FaceType.values()) {
				ItemStack loaded = new ItemStack(ModContent.PEELER);
				HeldFace.set(loaded, type);
				inventory.setItem(type.ordinal() < 9 ? type.ordinal() : 18 + type.ordinal(), loaded);
				inventory.setItem(type.ordinal() < 9 ? 9 + type.ordinal() : 9 + type.ordinal(), ModContent.looseFace(type));
			}
			Game.teleport(serverPlayer(), level, 0.5, GROUND, 2.2, 0, 8);
		}));
		after(10, () -> client.setScreen(new InventoryScreen(client.player)));
		shoot("w10-items");
		after(1, () -> client.setScreen(null));

		// 10. Save, quit, come back.
		after(5, this::leaveWorld);
		after(20, this::reopenWorld);
		when("world again", 2400, this::inWorld, () -> { });
		after(60, () -> {
			onServer(level -> {
				Container barrel = (Container) Faces.getStuck(level, target(FaceType.BARREL), Direction.NORTH).container();
				check(barrel.getItem(4).is(Items.DIAMOND) && barrel.getItem(4).getCount() == 12 && barrel.getItem(22).is(Items.GOLDEN_APPLE), "the barrel face kept its diamonds after reloading");
			});
			stand(66.8, GROUND, 1.5, 48, 5);
		});
		when("lantern room", 200, () -> client.level.getBlockState(LANTERN).is(Blocks.STONE_BRICKS), () -> { });
		after(20, () -> checkLantern(" after reloading"));
		shoot("w11-lantern-reloaded");
		// Makes the game work the light out again, which it can only do if it knows about the face.
		after(1, () -> onServer(level -> level.setBlockAndUpdate(LANTERN.north(), Blocks.STONE.defaultBlockState())));
		after(20, () -> {
			check(light(LANTERN.north(2)) == 0, "a block in front covers the lantern: " + light(LANTERN.north(2)));
			onServer(level -> level.setBlockAndUpdate(LANTERN.north(), Blocks.AIR.defaultBlockState()));
		});
		after(20, () -> {
			checkLantern(" when that is gone");
			finish();
		});
	}

	private void checkLantern(String when) {
		check(light(LANTERN.north()) == 14, "the lantern face lights its own room" + when + ": " + light(LANTERN.north()));
		check(light(LANTERN.south()) == 0, "and leaves the room behind it dark: " + light(LANTERN.south()));
	}

	private int light(BlockPos pos) {
		return client.level.getBrightness(LightLayer.BLOCK, pos);
	}

	private boolean lit(BlockPos lamp) {
		return client.level.getBlockState(lamp).getValue(RedstoneLampBlock.LIT);
	}

	private static boolean lidOpen() {
		return ClientFaces.at(target(FaceType.BARREL)).stream().anyMatch(FaceSync.Side::active);
	}

	private static int countBricks(ServerLevel level) {
		int count = 0;
		for (BlockPos pos : BlockPos.betweenClosed(40, GROUND, 9, 48, GROUND + 4, 9)) {
			count += level.getBlockState(pos).is(Blocks.STONE_BRICKS) ? 1 : 0;
		}
		return count;
	}

	private static BlockPos source(FaceType type) {
		return new BlockPos(FACES.indexOf(type) * 2 - 5, GROUND, WALL_Z - 1);
	}

	private static BlockPos target(FaceType type) {
		return new BlockPos(FACES.indexOf(type) * 2 - 5, GROUND + 2, WALL_Z);
	}
}
