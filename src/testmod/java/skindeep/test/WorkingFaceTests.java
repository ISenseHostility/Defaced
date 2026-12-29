package skindeep.test;

import com.mojang.serialization.DynamicOps;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import skindeep.ChunkFaces;
import skindeep.FaceType;
import skindeep.Faces;
import skindeep.ModContent;

/** Crafting table, barrel, jack o'lantern, redstone, TNT and honey faces. */
public class WorkingFaceTests implements FabricGameTest {
	private static final BlockPos WALL = new BlockPos(4, 2, 4);

	private static boolean stick(GameTestHelper t, BlockPos pos, Direction side, FaceType type) {
		return Faces.stick(t.getLevel(), t.absolutePos(pos), side, type);
	}

	private static FaceType peel(GameTestHelper t, BlockPos pos, Direction side) {
		return Faces.peel(t.getLevel(), t.absolutePos(pos), side);
	}

	private static Container barrel(GameTestHelper t, Direction side) {
		return (Container) Faces.getStuck(t.getLevel(), t.absolutePos(WALL), side).container();
	}

	private static boolean lidOpen(GameTestHelper t, Direction side) {
		return Faces.getStuck(t.getLevel(), t.absolutePos(WALL), side).isActive();
	}

	private static AABB area(GameTestHelper t) {
		return new AABB(t.absolutePos(BlockPos.ZERO)).expandTowards(8, 8, 8);
	}

	private static int dropped(GameTestHelper t, Item item) {
		return t.getLevel().getEntitiesOfClass(ItemEntity.class, area(t), e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
	}

	private static List<PrimedTnt> lit(GameTestHelper t) {
		return t.getLevel().getEntitiesOfClass(PrimedTnt.class, area(t).inflate(2));
	}

	private static ServerPlayer player(GameTestHelper t, ItemStack held) {
		ServerPlayer player = t.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.moveTo(Vec3.atBottomCenterOf(t.absolutePos(WALL.north(2).below())));
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		return player;
	}

	private static void click(GameTestHelper t, ServerPlayer player, BlockPos pos, Direction side) {
		BlockPos at = t.absolutePos(pos);
		player.gameMode.useItemOn(player, t.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(at).relative(side, 0.5), side, at, false));
	}

	private static void floor(GameTestHelper t, Block block) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> t.setBlock(pos, block));
	}

	// ---- barrel ----

	@GameTest(template = EMPTY_STRUCTURE)
	public void barrelFaceHoldsThingsAndDropsThem(GameTestHelper t) {
		t.setBlock(WALL, Blocks.STONE);
		stick(t, WALL, Direction.NORTH, FaceType.BARREL);
		stick(t, WALL, Direction.SOUTH, FaceType.BARREL);
		barrel(t, Direction.NORTH).setItem(26, new ItemStack(Items.EMERALD, 33));
		t.assertTrue(barrel(t, Direction.SOUTH).isEmpty(), "two barrel faces on one block should not share their contents");

		ChunkFaces live = t.getLevel().getChunkAt(t.absolutePos(WALL)).getAttached(ModContent.CHUNK_FACES);
		DynamicOps<Tag> ops = t.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		Tag saved = ChunkFaces.CODEC.encodeStart(ops, live).getOrThrow();
		Tag again = ChunkFaces.CODEC.encodeStart(ops, ChunkFaces.CODEC.parse(ops, saved).getOrThrow()).getOrThrow();
		t.assertTrue(again.toString().contains("emerald") && again.toString().contains("count:33"), "contents should survive saving");

		t.getLevel().destroyBlock(t.absolutePos(WALL), false);
		t.assertTrue(dropped(t, Items.EMERALD) == 33, "contents should drop once: " + dropped(t, Items.EMERALD));
		t.assertTrue(dropped(t, ModContent.looseFace(FaceType.BARREL).getItem()) == 2, "and both faces");
		t.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void barrelLidIsOpenWhileAnyoneIsLooking(GameTestHelper t) {
		t.setBlock(WALL, Blocks.STONE);
		stick(t, WALL, Direction.NORTH, FaceType.BARREL);
		ServerPlayer one = player(t, ItemStack.EMPTY), two = player(t, ItemStack.EMPTY);
		t.assertTrue(!lidOpen(t, Direction.NORTH), "should start closed");
		click(t, one, WALL, Direction.NORTH);
		click(t, two, WALL, Direction.NORTH);
		t.assertTrue(lidOpen(t, Direction.NORTH) && one.containerMenu != one.inventoryMenu, "should open");
		one.closeContainer();
		t.assertTrue(lidOpen(t, Direction.NORTH), "the other player is still looking");
		// Leaving the game with the screen open must not leave the lid open for good.
		two.discard();
		t.assertTrue(!lidOpen(t, Direction.NORTH), "should close behind the last one");
		click(t, one, WALL, Direction.NORTH);
		peel(t, WALL, Direction.NORTH);
		t.assertTrue(!one.containerMenu.stillValid(one), "the screen should close once the face is gone");
		one.closeContainer();
		one.discard();
		t.succeed();
	}

	/** The game fills barrels in villages and shipwrecks when someone first opens them. Peeling one must not lose the loot. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void peelingAnUnopenedBarrelKeepsItsLoot(GameTestHelper t) {
		t.setBlock(WALL, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
		t.<BarrelBlockEntity>getBlockEntity(WALL).setLootTable(BuiltInLootTables.SHIPWRECK_SUPPLY, 1);
		t.assertTrue(peel(t, WALL, Direction.NORTH) == null, "a barrel's face is its lid");
		t.assertTrue(peel(t, WALL, Direction.UP) == FaceType.BARREL, "the lid should peel");
		t.getLevel().destroyBlock(t.absolutePos(WALL), false);
		t.assertTrue(!t.getLevel().getEntitiesOfClass(ItemEntity.class, area(t)).isEmpty(), "the loot should drop");
		t.assertTrue(dropped(t, Items.BARREL) == 0, "but no barrel");
		t.succeed();
	}

	// ---- crafting table ----

	@GameTest(template = EMPTY_STRUCTURE)
	public void craftingTableFaceCrafts(GameTestHelper t) {
		t.setBlock(WALL, Blocks.DIRT);
		stick(t, WALL, Direction.NORTH, FaceType.CRAFTING_TABLE);
		ServerPlayer player = player(t, ItemStack.EMPTY);
		click(t, player, WALL, Direction.NORTH);
		t.assertTrue(player.containerMenu instanceof CraftingMenu, "should open a crafting grid");
		t.assertTrue(player.containerMenu.stillValid(player), "and keep it open, though there is no crafting table block");
		for (int slot : new int[] {1, 2, 3, 5, 8}) {
			player.containerMenu.getSlot(slot).set(new ItemStack(slot < 4 ? Items.IRON_INGOT : Items.STICK));
		}
		t.assertTrue(player.containerMenu.getSlot(0).getItem().is(Items.IRON_PICKAXE), "should make an iron pickaxe");
		peel(t, WALL, Direction.NORTH);
		t.assertTrue(!player.containerMenu.stillValid(player), "should close once the face is gone");
		player.closeContainer();
		t.assertTrue(player.getInventory().countItem(Items.IRON_INGOT) == 3, "what was in the grid should come back");
		player.discard();
		t.succeed();
	}

	// ---- light ----

	private static int light(GameTestHelper t, BlockPos pos) {
		return t.getLevel().getBrightness(LightLayer.BLOCK, t.absolutePos(pos));
	}

	/** A stone box with a wall down the middle: one dark room on each side. */
	private static void twoRooms(GameTestHelper t) {
		BlockPos.betweenClosed(1, 1, 1, 7, 5, 7).forEach(pos -> t.setBlock(pos, Blocks.STONE));
		BlockPos.betweenClosed(2, 2, 2, 6, 4, 3).forEach(pos -> t.setBlock(pos, Blocks.AIR));
		BlockPos.betweenClosed(2, 2, 5, 6, 4, 6).forEach(pos -> t.setBlock(pos, Blocks.AIR));
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void lanternFaceLightsOnlyItsOwnSideOfTheWall(GameTestHelper t) {
		twoRooms(t);
		BlockPos wall = new BlockPos(4, 3, 4), front = wall.north(), behind = wall.south();
		stick(t, wall, Direction.NORTH, FaceType.JACK_O_LANTERN);
		t.runAfterDelay(20, () -> {
			t.assertTrue(light(t, front) == 14, "in front should be as bright as in front of the block: " + light(t, front));
			t.assertTrue(light(t, front.west(2)) == 12, "and fade with distance: " + light(t, front.west(2)));
			t.assertTrue(light(t, behind) == 0, "behind the wall should stay dark: " + light(t, behind));
			// A second light into the same space must not be lost when the first one goes.
			stick(t, front.above(2), Direction.DOWN, FaceType.MAGMA);
			peel(t, wall, Direction.NORTH);
		});
		t.runAfterDelay(40, () -> {
			t.assertTrue(light(t, front) == 1, "only the glow of the magma face above should be left: " + light(t, front));
			stick(t, wall, Direction.NORTH, FaceType.JACK_O_LANTERN);
		});
		t.runAfterDelay(60, () -> {
			t.assertTrue(light(t, front) == 14, "should be bright again: " + light(t, front));
			t.setBlock(front, Blocks.DEEPSLATE);
		});
		t.runAfterDelay(80, () -> {
			t.assertTrue(light(t, front.north()) == 0, "a block in front should cover the light: " + light(t, front.north()));
			t.setBlock(front, Blocks.AIR);
		});
		t.runAfterDelay(100, () -> {
			t.assertTrue(light(t, front) == 14, "and uncover it when it goes: " + light(t, front));
			t.getLevel().destroyBlock(t.absolutePos(wall), false);
		});
		t.runAfterDelay(120, () -> {
			t.assertTrue(light(t, front) == 1 && light(t, behind) == 0, "should go dark with the block, but for the magma face: " + light(t, front));
			t.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void furnaceFaceGlowsWhileItBurns(GameTestHelper t) {
		twoRooms(t);
		BlockPos wall = new BlockPos(4, 3, 4);
		stick(t, wall, Direction.SOUTH, FaceType.FURNACE);
		Container furnace = (Container) Faces.getStuck(t.getLevel(), t.absolutePos(wall), Direction.SOUTH).container();
		furnace.setItem(0, new ItemStack(Items.RAW_IRON));
		furnace.setItem(1, new ItemStack(Items.STICK));
		t.runAfterDelay(20, () -> t.assertTrue(light(t, wall.south()) == 12, "should glow like a furnace: " + light(t, wall.south())));
		t.runAfterDelay(150, () -> {
			t.assertTrue(light(t, wall.south()) == 0, "should go dark when the fuel runs out: " + light(t, wall.south()));
			t.succeed();
		});
	}

	// ---- redstone ----

	@GameTest(template = EMPTY_STRUCTURE)
	public void redstoneFacePowersOnlyWhatIsInFront(GameTestHelper t) {
		floor(t, Blocks.STONE);
		t.setBlock(WALL, Blocks.STONE);
		t.setBlock(WALL.north(), Blocks.REDSTONE_LAMP);
		t.setBlock(WALL.south(), Blocks.REDSTONE_LAMP);
		t.setBlock(WALL.east(), Blocks.REDSTONE_WIRE);
		stick(t, WALL, Direction.NORTH, FaceType.REDSTONE);
		t.assertBlockProperty(WALL.north(), RedstoneLampBlock.LIT, true);
		t.assertBlockProperty(WALL.south(), RedstoneLampBlock.LIT, false);
		t.assertBlockProperty(WALL.east(), RedStoneWireBlock.POWER, 0);
		stick(t, WALL, Direction.EAST, FaceType.REDSTONE);
		t.assertBlockProperty(WALL.east(), RedStoneWireBlock.POWER, 15);
		peel(t, WALL, Direction.EAST);
		t.assertBlockProperty(WALL.east(), RedStoneWireBlock.POWER, 0);
		t.assertTrue(t.getLevel().hasNeighborSignal(t.absolutePos(WALL.north())), "something placed there later should find power too");
		t.getLevel().destroyBlock(t.absolutePos(WALL), false);
		t.runAfterDelay(10, () -> {
			t.assertBlockProperty(WALL.north(), RedstoneLampBlock.LIT, false);
			t.succeed();
		});
	}

	// ---- TNT ----

	@GameTest(template = EMPTY_STRUCTURE)
	public void redstoneSetsOffTntFaces(GameTestHelper t) {
		t.setBlock(WALL, Blocks.STONE);
		stick(t, WALL, Direction.NORTH, FaceType.TNT);
		t.setBlock(WALL.east(), Blocks.STONE);
		t.assertTrue(lit(t).isEmpty(), "an ordinary change next door should not set it off");
		t.setBlock(WALL.above(), Blocks.REDSTONE_BLOCK);
		t.assertTrue(lit(t).size() == 1, "redstone should");
		t.assertTrue(Faces.get(t.getLevel(), t.absolutePos(WALL), Direction.NORTH) == null, "and use up the face");
		t.assertBlockPresent(Blocks.STONE, WALL);
		stick(t, WALL, Direction.UP, FaceType.TNT);
		t.assertTrue(lit(t).size() == 2, "sticking one on a powered block should set it off at once");
		// The redstone face and the TNT face are on different blocks, touching.
		t.setBlock(WALL.above(), Blocks.AIR);
		stick(t, WALL, Direction.NORTH, FaceType.TNT);
		stick(t, WALL.east(), Direction.WEST, FaceType.REDSTONE);
		t.assertTrue(lit(t).size() == 3, "a redstone face should set it off too");
		lit(t).forEach(PrimedTnt::discard);
		t.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void flintAndSteelSetsOffTntFaces(GameTestHelper t) {
		t.setBlock(WALL, Blocks.STONE);
		stick(t, WALL, Direction.NORTH, FaceType.TNT);
		ServerPlayer player = player(t, new ItemStack(Items.FLINT_AND_STEEL));
		click(t, player, WALL, Direction.NORTH);
		t.assertTrue(lit(t).size() == 1 && lit(t).getFirst().getOwner() == player, "should light, and be the player's doing");
		t.assertTrue(player.getMainHandItem().getDamageValue() == 1, "should wear out the flint and steel");
		t.assertBlockPresent(Blocks.AIR, WALL.north());
		lit(t).forEach(PrimedTnt::discard);
		player.discard();
		t.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void burningArrowsSetOffTntFaces(GameTestHelper t) {
		t.setBlock(WALL, Blocks.STONE);
		t.setBlock(WALL.east(2), Blocks.STONE);
		stick(t, WALL, Direction.NORTH, FaceType.TNT);
		stick(t, WALL.east(2), Direction.NORTH, FaceType.TNT);
		shoot(t, WALL, true);
		shoot(t, WALL.east(2), false);
		t.runAfterDelay(10, () -> {
			t.assertTrue(Faces.get(t.getLevel(), t.absolutePos(WALL), Direction.NORTH) == null, "a burning arrow should set it off");
			t.assertTrue(Faces.get(t.getLevel(), t.absolutePos(WALL.east(2)), Direction.NORTH) == FaceType.TNT, "an ordinary one should not");
			lit(t).forEach(PrimedTnt::discard);
			t.succeed();
		});
	}

	private static void shoot(GameTestHelper t, BlockPos at, boolean burning) {
		Vec3 from = Vec3.atCenterOf(t.absolutePos(at.north(3)));
		Arrow arrow = new Arrow(t.getLevel(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
		if (burning) {
			arrow.igniteForSeconds(100);
		}
		arrow.shoot(0, 0, 1, 2, 0);
		t.getLevel().addFreshEntity(arrow);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void explosionsSetOffTntFaces(GameTestHelper t) {
		t.setBlock(WALL, Blocks.DIRT);
		stick(t, WALL, Direction.UP, FaceType.TNT);
		Vec3 near = Vec3.atCenterOf(t.absolutePos(WALL.south()));
		t.getLevel().explode(null, near.x, near.y, near.z, 1.5F, Level.ExplosionInteraction.BLOCK);
		t.assertBlockPresent(Blocks.AIR, WALL);
		t.assertTrue(lit(t).size() == 1 && lit(t).getFirst().getFuse() < 40, "should go off soon after");
		t.assertTrue(dropped(t, ModContent.looseFace(FaceType.TNT).getItem()) == 0, "and not also drop");
		lit(t).forEach(PrimedTnt::discard);
		t.succeed();
	}

	// ---- honey ----

	@GameTest(template = EMPTY_STRUCTURE)
	public void honeyFaceSlowsAndCushions(GameTestHelper t) {
		floor(t, Blocks.STONE);
		for (int x = 0; x < 8; x++) {
			stick(t, new BlockPos(x, 1, 2), Direction.UP, FaceType.HONEY);
		}
		Pig fallsOnHoney = t.spawnWithNoFreeWill(EntityType.PIG, new Vec3(6.5, 7.5, 2.5));
		Pig fallsOnStone = t.spawnWithNoFreeWill(EntityType.PIG, new Vec3(6.5, 7.5, 5.5));
		Pig onHoney = t.spawnWithNoFreeWill(EntityType.PIG, new Vec3(1.5, 2, 2.5));
		Pig onStone = t.spawnWithNoFreeWill(EntityType.PIG, new Vec3(1.5, 2, 5.5));
		// As if they had fallen from five blocks higher up.
		fallsOnHoney.fallDistance = fallsOnStone.fallDistance = 5;
		double start = onHoney.getX();
		t.runAfterDelay(5, () -> List.of(onHoney, onStone).forEach(pig -> pig.setDeltaMovement(0.5, 0, 0)));
		t.runAfterDelay(60, () -> {
			double honey = onHoney.getX() - start, stone = onStone.getX() - start;
			t.assertTrue(honey > 0 && honey < stone * 0.8, "should not get as far: honey " + honey + ", stone " + stone);
			float soft = fallsOnHoney.getMaxHealth() - fallsOnHoney.getHealth(), hard = fallsOnStone.getMaxHealth() - fallsOnStone.getHealth();
			t.assertTrue(hard >= 6 && soft < hard / 2, "should cushion the fall: honey " + soft + ", stone " + hard);
			t.succeed();
		});
	}
}
