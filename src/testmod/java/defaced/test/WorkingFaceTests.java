package defaced.test;

import com.mojang.serialization.DynamicOps;
import defaced.ChunkFaces;
import defaced.FaceType;
import defaced.Faces;
import defaced.ModContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Crafting table, barrel, jack o'lantern, redstone, TNT and honey faces. */
public class WorkingFaceTests {
	private static final BlockPos WALL = new BlockPos(4, 2, 4);

	private static boolean stick(Bench t, BlockPos pos, Direction side, FaceType type) {
		return Faces.stick(t.getLevel(), t.absolutePos(pos), side, type);
	}

	private static FaceType peel(Bench t, BlockPos pos, Direction side) {
		return Faces.peel(t.getLevel(), t.absolutePos(pos), side);
	}

	private static Container barrel(Bench t, Direction side) {
		return (Container) Faces.getStuck(t.getLevel(), t.absolutePos(WALL), side).container();
	}

	private static boolean lidOpen(Bench t, Direction side) {
		return Faces.getStuck(t.getLevel(), t.absolutePos(WALL), side).isActive();
	}

	private static AABB area(Bench t) {
		return new AABB(t.absolutePos(BlockPos.ZERO)).expandTowards(8, 8, 8);
	}

	private static int dropped(Bench t, Item item) {
		return t.getLevel().getEntitiesOfClass(ItemEntity.class, area(t), e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
	}

	private static List<PrimedTnt> lit(Bench t) {
		return t.getLevel().getEntitiesOfClass(PrimedTnt.class, area(t).inflate(2));
	}

	private static ServerPlayer player(Bench t, ItemStack held) {
		ServerPlayer player = t.join();
		Game.move(player, Vec3.atBottomCenterOf(t.absolutePos(WALL.north(2).below())));
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		return player;
	}

	private static void click(Bench t, ServerPlayer player, BlockPos pos, Direction side) {
		BlockPos at = t.absolutePos(pos);
		player.gameMode.useItemOn(player, t.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(at).relative(side, 0.5), side, at, false));
	}

	private static void floor(Bench t, Block block) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> t.setBlock(pos, block));
	}

	// ---- barrel ----

	@Test
	public void barrelFaceHoldsThingsAndDropsThem(Bench t) {
		t.setBlock(WALL, Blocks.STONE);
		stick(t, WALL, Direction.NORTH, FaceType.BARREL);
		stick(t, WALL, Direction.SOUTH, FaceType.BARREL);
		barrel(t, Direction.NORTH).setItem(26, new ItemStack(Items.EMERALD, 33));
		t.assertTrue(barrel(t, Direction.SOUTH).isEmpty(), "two barrel faces on one block should not share their contents");

		ChunkFaces live = ChunkFaces.of(t.getLevel().getChunkAt(t.absolutePos(WALL)));
		DynamicOps<Tag> ops = Game.ops(t.getLevel());
		Tag saved = Game.ok(ChunkFaces.CODEC.encodeStart(ops, live));
		Tag again = Game.ok(ChunkFaces.CODEC.encodeStart(ops, Game.ok(ChunkFaces.CODEC.parse(ops, saved))));
		t.assertTrue(again.toString().contains("emerald") && again.toString().contains("ount:33"), "contents should survive saving");

		t.getLevel().destroyBlock(t.absolutePos(WALL), false);
		t.assertTrue(dropped(t, Items.EMERALD) == 33, "contents should drop once: " + dropped(t, Items.EMERALD));
		t.assertTrue(dropped(t, ModContent.looseFace(FaceType.BARREL).getItem()) == 2, "and both faces");
		t.succeed();
	}

	@Test
	public void barrelLidIsOpenWhileAnyoneIsLooking(Bench t) {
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
	@Test
	public void peelingAnUnopenedBarrelKeepsItsLoot(Bench t) {
		t.setBlock(WALL, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
		BarrelBlockEntity barrel = t.getBlockEntity(WALL);
		barrel.setLootTable(BuiltInLootTables.SHIPWRECK_SUPPLY/*? if <26 {*/, 1/*?}*/);
		t.assertTrue(peel(t, WALL, Direction.NORTH) == null, "a barrel's face is its lid");
		t.assertTrue(peel(t, WALL, Direction.UP) == FaceType.BARREL, "the lid should peel");
		t.getLevel().destroyBlock(t.absolutePos(WALL), false);
		t.assertTrue(!t.getLevel().getEntitiesOfClass(ItemEntity.class, area(t)).isEmpty(), "the loot should drop");
		t.assertTrue(dropped(t, Items.BARREL) == 0, "but no barrel");
		t.succeed();
	}

	// ---- hoppers ----

	private static Container hopper(Bench t, BlockPos pos, Direction facing) {
		t.setBlock(pos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, facing));
		return t.getBlockEntity(pos);
	}

	private static int count(Container container, Item item) {
		return container.countItem(item);
	}

	@Test(ticks = 600)
	public void hoppersFillAndEmptyFurnaceFaces(Bench t) {
		t.setBlock(WALL, Blocks.DIRT);
		stick(t, WALL, Direction.NORTH, FaceType.FURNACE);
		Container above = hopper(t, WALL.above(), Direction.DOWN), beside = hopper(t, WALL.east(), Direction.WEST), below = hopper(t, WALL.below(), Direction.DOWN);
		above.setItem(0, new ItemStack(Items.RAW_IRON, 2));
		beside.setItem(0, new ItemStack(Items.COAL));
		t.runAfterDelay(60, () -> {
			Container furnace = barrel(t, Direction.NORTH);
			t.assertTrue(count(above, Items.RAW_IRON) == 0 && count(furnace, Items.RAW_IRON) == 2, "the one on top should put in what smelts: " + count(furnace, Items.RAW_IRON));
			t.assertTrue(count(beside, Items.COAL) == 0 && Faces.getStuck(t.getLevel(), t.absolutePos(WALL), Direction.NORTH).isActive(), "the one beside it should put in the fuel");
			t.assertTrue(count(below, Items.RAW_IRON) == 0, "and the one below should leave all that alone");
		});
		t.succeedWhen(() -> {
			int out = count(below, Items.IRON_INGOT), left = count(barrel(t, Direction.NORTH), Items.IRON_INGOT);
			t.assertTrue(out == 2 && left == 0, "the one below should take out both ingots: " + out + ", with " + left + " left inside");
		});
	}

	@Test(ticks = 300)
	public void hoppersFillAndEmptyBarrelFaces(Bench t) {
		t.setBlock(WALL, Blocks.STONE);
		stick(t, WALL, Direction.NORTH, FaceType.BARREL);
		stick(t, WALL, Direction.SOUTH, FaceType.BARREL);
		Container into = hopper(t, WALL.south(), Direction.NORTH);
		into.setItem(2, new ItemStack(Items.EMERALD, 5));
		t.runAfterDelay(80, () -> {
			t.assertTrue(count(into, Items.EMERALD) == 0 && count(barrel(t, Direction.SOUTH), Items.EMERALD) == 5, "should fill the face it touches: " + count(barrel(t, Direction.SOUTH), Items.EMERALD));
			t.assertTrue(barrel(t, Direction.NORTH).isEmpty(), "and not the one on the other side");
			barrel(t, Direction.NORTH).setItem(20, new ItemStack(Items.DIAMOND, 3));
			hopper(t, WALL.below(), Direction.DOWN);
		});
		t.runAfterDelay(240, () -> {
			Container below = t.getBlockEntity(WALL.below());
			t.assertTrue(count(below, Items.EMERALD) == 5 && count(below, Items.DIAMOND) == 3, "one below should empty both: " + count(below, Items.EMERALD) + " and " + count(below, Items.DIAMOND));
			t.assertTrue(barrel(t, Direction.NORTH).isEmpty() && barrel(t, Direction.SOUTH).isEmpty(), "with nothing left behind");
			peel(t, WALL, Direction.NORTH);
			peel(t, WALL, Direction.SOUTH);
			into.setItem(0, new ItemStack(Items.EMERALD));
		});
		t.runAfterDelay(270, () -> {
			t.assertTrue(count(into, Items.EMERALD) == 1, "should stop once the faces are gone");
			t.succeed();
		});
	}

	@Test(ticks = 200)
	public void hoppersPreferTheBlockItself(Bench t) {
		t.setBlock(WALL, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
		stick(t, WALL, Direction.NORTH, FaceType.BARREL);
		Container into = hopper(t, WALL.north(), Direction.SOUTH);
		into.setItem(0, new ItemStack(Items.EMERALD, 2));
		// A minecart takes things out in the same way as a hopper block.
		barrel(t, Direction.NORTH).setItem(0, new ItemStack(Items.DIAMOND));
		BlockPos rail = new BlockPos(1, 1, 1);
		t.setBlock(rail.below(), Blocks.STONE);
		t.setBlock(rail, Blocks.RAIL);
		t.setBlock(rail.above(), Blocks.STONE);
		stick(t, rail.above(), Direction.UP, FaceType.BARREL);
		Container inside = (Container) Faces.getStuck(t.getLevel(), t.absolutePos(rail.above()), Direction.UP).container();
		inside.setItem(7, new ItemStack(Items.GOLD_INGOT, 2));
		var cart = t.spawn(EntityType.HOPPER_MINECART, new Vec3(1.5, 1.0625, 1.5));
		t.succeedWhen(() -> {
			Container real = t.getBlockEntity(WALL);
			t.assertTrue(count(real, Items.EMERALD) == 2, "should fill a real barrel, and not the face on it: " + count(real, Items.EMERALD));
			t.assertTrue(count(barrel(t, Direction.NORTH), Items.DIAMOND) == 1, "the face should keep what it had");
			t.assertTrue(count(cart, Items.GOLD_INGOT) == 2 && inside.isEmpty(), "a minecart should empty the face above it: " + count(cart, Items.GOLD_INGOT));
		});
	}

	/** Some mods, such as Lithium, let hoppers sleep while there is nothing for them to do. */
	@Test(ticks = 400)
	public void idleHoppersNoticeFaces(Bench t) {
		BlockPos second = new BlockPos(1, 2, 1);
		t.setBlock(WALL, Blocks.STONE);
		t.setBlock(second, Blocks.STONE);
		stick(t, second, Direction.UP, FaceType.BARREL);
		Container into = hopper(t, WALL.north(), Direction.SOUTH), out = hopper(t, WALL.below(), Direction.DOWN), under = hopper(t, second.below(), Direction.DOWN);
		into.setItem(0, new ItemStack(Items.EMERALD, 2));
		t.runAfterDelay(150, () -> {
			stick(t, WALL, Direction.NORTH, FaceType.BARREL);
			((Container) Faces.getStuck(t.getLevel(), t.absolutePos(second), Direction.UP).container()).setItem(0, new ItemStack(Items.DIAMOND));
		});
		t.runAfterDelay(250, () -> {
			t.assertTrue(count(under, Items.DIAMOND) == 1, "should notice something new in a face that was empty for a while");
			t.assertTrue(count(into, Items.EMERALD) == 0, "should notice a new face to put things in");
			t.assertTrue(count(out, Items.EMERALD) == 2, "and one to take things out of: " + count(out, Items.EMERALD));
			t.succeed();
		});
	}

	// ---- droppers, crafters and comparators ----

	/** Gives it one short pulse of power, from below. */
	private static void pulse(Bench t, BlockPos pos) {
		t.setBlock(pos.below(), Blocks.REDSTONE_BLOCK);
		t.setBlock(pos.below(), Blocks.STONE);
	}

	@Test
	public void droppersFillFaces(Bench t) {
		t.setBlock(WALL, Blocks.DIRT);
		stick(t, WALL, Direction.NORTH, FaceType.BARREL);
		stick(t, WALL, Direction.WEST, FaceType.FURNACE);
		BlockPos one = WALL.north(), two = WALL.above();
		for (BlockPos pos : List.of(one, two)) {
			t.setBlock(pos, Blocks.DROPPER.defaultBlockState().setValue(DispenserBlock.FACING, pos == one ? Direction.SOUTH : Direction.DOWN));
		}
		Container first = t.getBlockEntity(one), second = t.getBlockEntity(two);
		first.setItem(4, new ItemStack(Items.EMERALD, 2));
		second.setItem(0, new ItemStack(Items.RAW_IRON));
		pulse(t, one);
		t.setBlock(two.above(), Blocks.REDSTONE_BLOCK);
		t.runAfterDelay(20, () -> {
			t.assertTrue(count(first, Items.EMERALD) == 1 && count(barrel(t, Direction.NORTH), Items.EMERALD) == 1, "should put one in the face it touches: " + count(barrel(t, Direction.NORTH), Items.EMERALD));
			t.assertTrue(count(second, Items.RAW_IRON) == 0 && count(barrel(t, Direction.NORTH), Items.RAW_IRON) + count(barrel(t, Direction.WEST), Items.RAW_IRON) == 1, "the one on top should put its item in one of them");
			for (int slot = 0; slot < 27; slot++) {
				barrel(t, Direction.NORTH).setItem(slot, new ItemStack(Items.STONE, 64));
			}
			pulse(t, one);
		});
		t.runAfterDelay(40, () -> {
			t.assertTrue(count(first, Items.EMERALD) == 1 && dropped(t, Items.EMERALD) == 0, "should keep what doesn't fit");
			peel(t, WALL, Direction.NORTH);
			peel(t, WALL, Direction.WEST);
			pulse(t, one);
		});
		t.runAfterDelay(60, () -> {
			t.assertTrue(count(first, Items.EMERALD) == 0 && dropped(t, Items.EMERALD) == 1, "and throw it out as usual once the faces are gone");
			t.succeed();
		});
	}

	//? if >=1.21 {
	@Test
	public void craftersFillFaces(Bench t) {
		t.setBlock(WALL, Blocks.DIRT);
		stick(t, WALL, Direction.NORTH, FaceType.BARREL);
		BlockPos at = WALL.north();
		t.setBlock(at, Blocks.CRAFTER.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.ORIENTATION, net.minecraft.core.FrontAndTop.SOUTH_UP));
		Container crafter = t.getBlockEntity(at);
		crafter.setItem(0, new ItemStack(Items.OAK_PLANKS, 2));
		crafter.setItem(3, new ItemStack(Items.OAK_PLANKS, 2));
		pulse(t, at);
		t.runAfterDelay(20, () -> {
			t.assertTrue(count(barrel(t, Direction.NORTH), Items.STICK) == 4 && dropped(t, Items.STICK) == 0, "should put the sticks in the face: " + count(barrel(t, Direction.NORTH), Items.STICK));
			for (int slot = 0; slot < 27; slot++) {
				barrel(t, Direction.NORTH).setItem(slot, slot == 0 ? new ItemStack(Items.STICK, 63) : new ItemStack(Items.STONE, 64));
			}
			pulse(t, at);
		});
		t.runAfterDelay(40, () -> {
			t.assertTrue(count(barrel(t, Direction.NORTH), Items.STICK) == 64 && dropped(t, Items.STICK) == 3, "should throw out what doesn't fit: " + dropped(t, Items.STICK));
			t.succeed();
		});
	}
	//?}

	private static int reads(Bench t, BlockPos pos) {
		return t.<ComparatorBlockEntity>getBlockEntity(pos).getOutputSignal();
	}

	@Test
	public void comparatorsReadFaces(Bench t) {
		floor(t, Blocks.STONE);
		t.setBlock(WALL, Blocks.DIRT);
		// One right next to it, and one with a block in between.
		BlockPos near = WALL.east(), far = WALL.west(2);
		t.setBlock(WALL.west(), Blocks.STONE);
		t.setBlock(near, Blocks.COMPARATOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
		t.setBlock(far, Blocks.COMPARATOR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
		stick(t, WALL, Direction.NORTH, FaceType.BARREL);
		t.runAfterDelay(10, () -> {
			t.assertTrue(reads(t, near) == 0 && reads(t, far) == 0, "an empty one should give nothing");
			barrel(t, Direction.NORTH).setItem(3, new ItemStack(Items.EMERALD));
		});
		t.runAfterDelay(20, () -> {
			t.assertTrue(reads(t, near) == 1 && reads(t, far) == 1, "one item should give 1: " + reads(t, near) + " and " + reads(t, far));
			for (int slot = 0; slot < 27; slot++) {
				barrel(t, Direction.NORTH).setItem(slot, new ItemStack(Items.STONE, 64));
			}
		});
		t.runAfterDelay(30, () -> {
			t.assertTrue(reads(t, near) == 15 && reads(t, far) == 15, "a full one should give 15: " + reads(t, near) + " and " + reads(t, far));
			stick(t, WALL, Direction.EAST, FaceType.FURNACE);
		});
		t.runAfterDelay(40, () -> {
			t.assertTrue(reads(t, near) == 0 && reads(t, far) == 15, "should read the face it touches first: " + reads(t, near) + " and " + reads(t, far));
			Container furnace = barrel(t, Direction.EAST);
			furnace.setItem(0, new ItemStack(Items.RAW_IRON, 64));
			furnace.setChanged();
		});
		t.runAfterDelay(50, () -> {
			t.assertTrue(reads(t, near) == 5, "a furnace with one of three slots full should give 5: " + reads(t, near));
			peel(t, WALL, Direction.NORTH);
			peel(t, WALL, Direction.EAST);
		});
		t.runAfterDelay(60, () -> {
			t.assertTrue(reads(t, near) == 0 && reads(t, far) == 0, "nothing should be left without faces: " + reads(t, near) + " and " + reads(t, far));
			t.succeed();
		});
	}

	// ---- crafting table ----

	@Test
	public void craftingTableFaceCrafts(Bench t) {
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

	private static int light(Bench t, BlockPos pos) {
		return t.getLevel().getBrightness(LightLayer.BLOCK, t.absolutePos(pos));
	}

	/** A stone box with a wall down the middle: one dark room on each side. */
	private static void twoRooms(Bench t) {
		BlockPos.betweenClosed(1, 1, 1, 7, 5, 7).forEach(pos -> t.setBlock(pos, Blocks.STONE));
		BlockPos.betweenClosed(2, 2, 2, 6, 4, 3).forEach(pos -> t.setBlock(pos, Blocks.AIR));
		BlockPos.betweenClosed(2, 2, 5, 6, 4, 6).forEach(pos -> t.setBlock(pos, Blocks.AIR));
	}

	@Test(ticks = 200)
	public void lanternFaceLightsOnlyItsOwnSideOfTheWall(Bench t) {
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

	@Test(ticks = 200)
	public void furnaceFaceGlowsWhileItBurns(Bench t) {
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

	@Test
	public void redstoneFacePowersOnlyWhatIsInFront(Bench t) {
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

	@Test
	public void redstoneSetsOffTntFaces(Bench t) {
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

	@Test
	public void flintAndSteelSetsOffTntFaces(Bench t) {
		t.setBlock(WALL, Blocks.STONE);
		stick(t, WALL, Direction.NORTH, FaceType.TNT);
		ServerPlayer player = player(t, new ItemStack(Items.FLINT_AND_STEEL));
		click(t, player, WALL, Direction.NORTH);
		t.assertTrue(lit(t).size() == 1 && lit(t).get(0).getOwner() == player, "should light, and be the player's doing");
		t.assertTrue(player.getMainHandItem().getDamageValue() == 1, "should wear out the flint and steel");
		t.assertBlockPresent(Blocks.AIR, WALL.north());
		lit(t).forEach(PrimedTnt::discard);
		player.discard();
		t.succeed();
	}

	@Test
	public void burningArrowsSetOffTntFaces(Bench t) {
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

	private static void shoot(Bench t, BlockPos at, boolean burning) {
		Vec3 from = Vec3.atCenterOf(t.absolutePos(at.north(3)));
		Arrow arrow = new Arrow(t.getLevel(), from.x, from.y, from.z/*? if >=1.21 {*/, new ItemStack(Items.ARROW), null/*?}*/);
		if (burning) {
			Game.ignite(arrow, 100);
		}
		arrow.shoot(0, 0, 1, 2, 0);
		t.getLevel().addFreshEntity(arrow);
	}

	@Test
	public void explosionsSetOffTntFaces(Bench t) {
		t.setBlock(WALL, Blocks.DIRT);
		stick(t, WALL, Direction.UP, FaceType.TNT);
		Vec3 near = Vec3.atCenterOf(t.absolutePos(WALL.south()));
		t.getLevel().explode(null, near.x, near.y, near.z, 1.5F, Level.ExplosionInteraction.BLOCK);
		t.assertBlockPresent(Blocks.AIR, WALL);
		t.assertTrue(lit(t).size() == 1 && lit(t).get(0).getFuse() < 40, "should go off soon after");
		t.assertTrue(dropped(t, ModContent.looseFace(FaceType.TNT).getItem()) == 0, "and not also drop");
		lit(t).forEach(PrimedTnt::discard);
		t.succeed();
	}

	//? if >=26 {
	/*@Test
	public void tntFacesStayPutWhenTntIsTurnedOff(Bench t) {
		t.setBlock(WALL, Blocks.STONE);
		stick(t, WALL, Direction.NORTH, FaceType.TNT);
		ServerPlayer player = player(t, new ItemStack(Items.FLINT_AND_STEEL));
		// The rule is for the whole world, where other tests light TNT too, so it has to be back on before anything else runs.
		var rules = t.getLevel().getGameRules();
		var rule = net.minecraft.world.level.gamerules.GameRules.TNT_EXPLODES;
		rules.set(rule, false, t.getLevel().getServer());
		boolean stays, wears;
		try {
			click(t, player, WALL, Direction.NORTH);
			t.setBlock(WALL.above(), Blocks.REDSTONE_BLOCK);
			stays = Faces.get(t.getLevel(), t.absolutePos(WALL), Direction.NORTH) == FaceType.TNT && lit(t).isEmpty();
			wears = player.getMainHandItem().isDamaged();
		} finally {
			rules.set(rule, true, t.getLevel().getServer());
		}
		lit(t).forEach(PrimedTnt::discard);
		player.discard();
		t.assertTrue(stays, "nothing should light it, or use it up");
		t.assertTrue(!wears, "and trying should not wear out the flint and steel");
		t.setBlock(WALL.above(), Blocks.AIR);
		t.setBlock(WALL.above(), Blocks.REDSTONE_BLOCK);
		t.assertTrue(lit(t).size() == 1, "should light again once it is turned back on");
		lit(t).forEach(PrimedTnt::discard);
		t.succeed();
	}
	*///?}

	// ---- honey ----

	@Test
	public void honeyFaceSlowsAndCushions(Bench t) {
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
