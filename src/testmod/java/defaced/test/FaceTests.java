package defaced.test;

import com.mojang.serialization.DynamicOps;
import defaced.ChunkFaces;
import defaced.FaceType;
import defaced.Faces;
import defaced.HeldFace;
import defaced.ModContent;
import defaced.StuckFace;
import defaced.furnace.FaceFurnace;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class FaceTests {
	private static final BlockPos A = new BlockPos(2, 1, 2);
	private static final BlockPos B = new BlockPos(5, 1, 5);

	// ---- helpers ----

	private static FaceType peel(Bench t, BlockPos pos, Direction side) {
		return Faces.peel(t.getLevel(), t.absolutePos(pos), side);
	}

	private static boolean stick(Bench t, BlockPos pos, Direction side, FaceType type) {
		return Faces.stick(t.getLevel(), t.absolutePos(pos), side, type);
	}

	private static FaceType at(Bench t, BlockPos pos, Direction side) {
		return Faces.get(t.getLevel(), t.absolutePos(pos), side);
	}

	private static FaceFurnace furnace(Bench t, BlockPos pos, Direction side) {
		return (FaceFurnace) Faces.getStuck(t.getLevel(), t.absolutePos(pos), side).container();
	}

	private static int dropped(Bench t, Item item) {
		AABB area = new AABB(t.absolutePos(BlockPos.ZERO)).inflate(9);
		return t.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
	}

	private static void floor(Bench t, Block block) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				t.setBlock(x, 1, z, block);
			}
		}
	}

	private static ServerPlayer player(Bench t, ItemStack held) {
		ServerPlayer player = t.join();
		Game.move(player, Vec3.atCenterOf(t.absolutePos(new BlockPos(3, 2, 3))));
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		return player;
	}

	private static void click(Bench t, ServerPlayer player, BlockPos pos, Direction side) {
		BlockPos at = t.absolutePos(pos);
		player.gameMode.useItemOn(player, t.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(at).relative(side, 0.5), side, at, false));
	}

	// ---- peeling ----

	@Test
	public void peeledFurnaceGoesBlankAndComesBackWithItsContents(Bench t) {
		t.setBlock(A, Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.FACING, Direction.WEST));
		AbstractFurnaceBlockEntity before = t.getBlockEntity(A);
		before.setItem(0, new ItemStack(Items.RAW_IRON, 5));

		t.assertTrue(peel(t, A, Direction.EAST) == null, "the back of a furnace has no face");
		t.assertTrue(peel(t, A, Direction.WEST) == FaceType.FURNACE, "the front should peel");
		t.assertBlockPresent(ModContent.BLANK_BLOCK, A);
		t.assertTrue(dropped(t, Items.RAW_IRON) == 0, "peeling should not spill the furnace");
		t.assertTrue(peel(t, A, Direction.WEST) == null, "a blank block has nothing left to peel");

		t.assertTrue(stick(t, A, Direction.UP, FaceType.FURNACE), "its own face should go back on");
		t.assertBlockProperty(A, AbstractFurnaceBlock.FACING, Direction.WEST);
		AbstractFurnaceBlockEntity after = t.getBlockEntity(A);
		t.assertTrue(after.getItem(0).is(Items.RAW_IRON) && after.getItem(0).getCount() == 5, "contents should survive");
		t.succeed();
	}

	@Test
	public void everyFaceCanBePeeledStuckAndTakenBack(Bench t) {
		t.setBlock(B, Blocks.STONE);
		for (FaceType type : FaceType.values()) {
			t.setBlock(A, type.sourceState());
			Direction side = Direction.NORTH;
			t.assertTrue(peel(t, A, side) == type, type + " should peel");
			t.assertTrue(stick(t, B, side, type), type + " should stick to stone");
			t.assertTrue(at(t, B, side) == type, type + " should be there");
			t.assertTrue(!stick(t, B, side, type), "only one face per side");
			t.assertTrue(peel(t, B, side) == type, type + " should peel back off");
			t.assertTrue(at(t, B, side) == null, type + " should be gone");
			t.assertTrue(stick(t, A, side, type), type + " should go home");
			t.assertBlockPresent(type.sourceState().getBlock(), A);
		}
		t.assertBlockPresent(Blocks.STONE, B);
		t.succeed();
	}

	@Test
	public void breakingABlankBlockCannotDuplicateIt(Bench t) {
		t.setBlock(A, Blocks.FURNACE);
		t.<AbstractFurnaceBlockEntity>getBlockEntity(A).setItem(0, new ItemStack(Items.RAW_IRON, 3));
		peel(t, A, Direction.NORTH);
		t.getLevel().destroyBlock(t.absolutePos(A), true);
		t.assertTrue(dropped(t, Items.FURNACE) == 0, "the furnace must not drop: its face is still out there");
		t.assertTrue(dropped(t, Items.RAW_IRON) == 3, "what was inside should drop");
		t.succeed();
	}

	@Test
	public void facesOnlyStickToFullBlocks(Bench t) {
		for (Block block : List.of(Blocks.STONE_SLAB, Blocks.CHEST, Blocks.OAK_FENCE, Blocks.TORCH)) {
			t.setBlock(A, block);
			t.assertTrue(!stick(t, A, Direction.UP, FaceType.SLIME), "should not stick to " + block);
		}
		t.succeed();
	}

	// ---- the player's side of it ----

	@Test
	public void peelerWorksByRightClicking(Bench t) {
		t.setBlock(A, Blocks.FURNACE);
		t.setBlock(B, Blocks.DIRT);
		ServerPlayer player = player(t, new ItemStack(ModContent.PEELER));

		click(t, player, A, Direction.SOUTH);
		t.assertTrue(HeldFace.block(player.getMainHandItem()) == null, "wrong side: nothing should happen");
		click(t, player, A, Direction.NORTH);
		t.assertTrue(player.containerMenu == player.inventoryMenu, "peeling should not open the furnace");
		t.assertTrue(HeldFace.block(player.getMainHandItem()) == FaceType.FURNACE, "the face should be on the blade");

		click(t, player, B, Direction.UP);
		t.assertTrue(at(t, B, Direction.UP) == FaceType.FURNACE, "the face should be on the dirt");
		t.assertTrue(HeldFace.block(player.getMainHandItem()) == null, "the blade should be empty again");

		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		click(t, player, B, Direction.NORTH);
		t.assertTrue(player.containerMenu == player.inventoryMenu, "a plain side of the dirt should do nothing");
		click(t, player, B, Direction.UP);
		t.assertTrue(player.containerMenu != player.inventoryMenu, "the furnace face should open");
		t.assertTrue(player.containerMenu.stillValid(player), "the screen should stay open");
		peel(t, B, Direction.UP);
		t.assertTrue(!player.containerMenu.stillValid(player), "the screen should close once the face is gone");
		player.closeContainer();

		player.setItemInHand(InteractionHand.MAIN_HAND, ModContent.looseFace(FaceType.SLIME).copyWithCount(2));
		click(t, player, B, Direction.UP);
		t.assertTrue(at(t, B, Direction.UP) == FaceType.SLIME, "a loose face should stick by hand");
		t.assertTrue(player.getMainHandItem().getCount() == 1, "and be used up");
		player.discard();
		t.succeed();
	}

	@Test
	public void peelerCanBeCrafted(Bench t) {
		ItemStack iron = new ItemStack(Items.IRON_INGOT), stick = new ItemStack(Items.STICK), none = ItemStack.EMPTY;
		ItemStack made = Game.craft(t.getLevel(), List.of(none, none, iron, none, iron, none, stick, none, none));
		t.assertTrue(made.is(ModContent.PEELER), "two iron ingots and a stick should make a Peeler");
		t.succeed();
	}

	/** The game only puts recipes in a player's recipe book when an advancement says so. */
	@Test
	public void theRecipeShowsUpOnceYouHaveIron(Bench t) {
		ServerPlayer player = player(t, ItemStack.EMPTY);
		t.assertTrue(!Game.knowsRecipe(player, "peeler"), "a new player shouldn't know it yet");
		player.getInventory().add(new ItemStack(Items.IRON_INGOT));
		net.minecraft.advancements.CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), new ItemStack(Items.IRON_INGOT));
		t.assertTrue(Game.knowsRecipe(player, "peeler"), "but iron should be all it takes");
		player.discard();
		t.succeed();
	}

	// ---- faces doing their job ----

	@Test(ticks = 2000)
	public void furnaceFaceSmeltsInADirtWall(Bench t) {
		t.setBlock(A, Blocks.DIRT);
		stick(t, A, Direction.NORTH, FaceType.FURNACE);
		furnace(t, A, Direction.NORTH).setItem(0, new ItemStack(Items.RAW_IRON));
		furnace(t, A, Direction.NORTH).setItem(1, new ItemStack(Items.STICK, 3));
		t.runAfterDelay(20, () -> t.assertTrue(furnace(t, A, Direction.NORTH).isActive(), "should be lit"));
		t.runAfterDelay(320, () -> {
			FaceFurnace furnace = furnace(t, A, Direction.NORTH);
			t.assertTrue(furnace.getItem(2).is(Items.IRON_INGOT), "should have smelted an ingot");
			t.assertTrue(!furnace.isActive(), "should have gone out");
			t.assertBlockPresent(Blocks.DIRT, A);
			t.succeed();
		});
	}

	@Test
	public void slimeFaceBreaksAFallAndBounces(Bench t) {
		floor(t, Blocks.STONE);
		stick(t, A, Direction.UP, FaceType.SLIME);
		Pig onSlime = t.spawnWithNoFreeWill(EntityType.PIG, new Vec3(2.5, 8, 2.5));
		Pig onStone = t.spawnWithNoFreeWill(EntityType.PIG, new Vec3(5.5, 8, 5.5));
		boolean[] bounced = new boolean[2];
		t.onEachTick(() -> {
			bounced[0] |= onSlime.getDeltaMovement().y > 0.3;
			bounced[1] |= onStone.getDeltaMovement().y > 0.3;
		});
		t.runAfterDelay(60, () -> {
			t.assertTrue(onStone.getHealth() < onStone.getMaxHealth(), "bare stone should hurt");
			t.assertTrue(onSlime.getHealth() == onSlime.getMaxHealth(), "slime should not hurt");
			t.assertTrue(bounced[0] && !bounced[1], "only slime should bounce");
			t.succeed();
		});
	}

	@Test
	public void magmaFaceBurnsWhateverStandsOnIt(Bench t) {
		floor(t, Blocks.STONE);
		stick(t, A, Direction.UP, FaceType.MAGMA);
		stick(t, B, Direction.NORTH, FaceType.MAGMA);
		Pig onMagma = t.spawnWithNoFreeWill(EntityType.PIG, new Vec3(2.5, 2, 2.5));
		Pig onSideMagma = t.spawnWithNoFreeWill(EntityType.PIG, new Vec3(5.5, 2, 5.5));
		t.runAfterDelay(40, () -> {
			t.assertTrue(onMagma.getHealth() < onMagma.getMaxHealth(), "magma on the floor should burn");
			t.assertTrue(onSideMagma.getHealth() == onSideMagma.getMaxHealth(), "magma on a side wall should not");
			t.succeed();
		});
	}

	@Test
	public void iceFaceIsSlippery(Bench t) {
		floor(t, Blocks.STONE);
		for (int x = 0; x < 8; x++) {
			stick(t, new BlockPos(x, 1, 2), Direction.UP, FaceType.ICE);
		}
		ItemEntity onIce = push(t, 2.5);
		ItemEntity onStone = push(t, 5.5);
		double start = onIce.getX();
		t.runAfterDelay(40, () -> {
			double ice = onIce.getX() - start, stone = onStone.getX() - start;
			t.assertTrue(ice > stone * 2, "should slide much further on ice: ice " + ice + ", stone " + stone);
			t.succeed();
		});
	}

	@Test
	public void boatsAndExperienceSlideOnIceFaces(Bench t) {
		floor(t, Blocks.STONE);
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 3; z++) {
				stick(t, new BlockPos(x, 1, z), Direction.UP, FaceType.ICE);
			}
		}
		var boat = /*? if >=26 {*//*EntityType.OAK_BOAT*//*?} else {*/EntityType.BOAT/*?}*/;
		List<Entity> onIce = List.of(t.spawn(boat, new Vec3(1.5, 2, 1.5)), t.spawn(EntityType.EXPERIENCE_ORB, new Vec3(0.5, 2, 0.5)));
		List<Entity> onStone = List.of(t.spawn(boat, new Vec3(1.5, 2, 6)), t.spawn(EntityType.EXPERIENCE_ORB, new Vec3(0.5, 2, 4)));
		t.runAfterDelay(10, () -> {
			for (int i = 0; i < 2; i++) {
				onIce.get(i).setDeltaMovement(0.1, 0, 0);
				onStone.get(i).setDeltaMovement(0.1, 0, 0);
			}
		});
		double[] from = {t.absoluteVec(new Vec3(1.5, 0, 0)).x, t.absoluteVec(new Vec3(0.5, 0, 0)).x};
		t.runAfterDelay(50, () -> {
			for (int i = 0; i < 2; i++) {
				double ice = onIce.get(i).getX() - from[i], stone = onStone.get(i).getX() - from[i];
				t.assertTrue(ice > stone * 2 && ice > 0.5, (i == 0 ? "a boat" : "experience") + " should slide much further on ice: ice " + ice + ", stone " + stone);
			}
			onIce.forEach(Entity::discard);
			onStone.forEach(Entity::discard);
			t.succeed();
		});
	}

	private static ItemEntity push(Bench t, double z) {
		Vec3 at = t.absoluteVec(new Vec3(1, 2, z));
		ItemEntity item = new ItemEntity(t.getLevel(), at.x, at.y, at.z, new ItemStack(Items.DIAMOND), 0.2, 0, 0);
		t.getLevel().addFreshEntity(item);
		return item;
	}

	/** Terrain is generated on other threads while the server waits for it. Waiting for the server there freezes the game. */
	@Test
	public void worldGenerationNeverWaitsForUs(Bench t) throws Exception {
		BlockPos pos = t.absolutePos(A);
		CompletableFuture.runAsync(() -> t.getLevel()./*? if >=26 {*//*updatePOIOnBlockStateChange*//*?} else {*/onBlockStateChange/*?}*/(pos, Blocks.STONE.defaultBlockState(), Blocks.AIR.defaultBlockState()))
			.get(5, TimeUnit.SECONDS);
		t.succeed();
	}

	/**
	 * Vanilla saves a chunk straight after telling mods that it is unloading, so a mod that throws there loses what was built.
	 * The Nether has no furnace faces in it, which is what used to break. The saving demo checks the result in a real game.
	 */
	@Test
	public void unloadingAChunkWithoutFacesIsHarmless(Bench t) {
		ServerLevel nether = t.getLevel().getServer().getLevel(Level.NETHER);
		Faces.chunkUnloaded(nether, nether.getChunk(500, 500));
		t.succeed();
	}

	// ---- losing the block behind, and saving ----

	@Test
	public void facesDropWhenTheirBlockBreaks(Bench t) {
		t.setBlock(A, Blocks.STONE);
		stick(t, A, Direction.UP, FaceType.SLIME);
		stick(t, A, Direction.NORTH, FaceType.FURNACE);
		furnace(t, A, Direction.NORTH).setItem(1, new ItemStack(Items.COAL, 7));
		t.setBlock(A, Blocks.POLISHED_ANDESITE);
		t.assertTrue(at(t, A, Direction.UP) == FaceType.SLIME, "faces should stay on when one full block replaces another");
		t.getLevel().destroyBlock(t.absolutePos(A), false);
		t.assertTrue(at(t, A, Direction.UP) == null && at(t, A, Direction.NORTH) == null, "no faces should be left in the air");
		t.assertTrue(dropped(t, ModContent.looseFace(FaceType.SLIME).getItem()) == 1, "slime face should drop");
		t.assertTrue(dropped(t, ModContent.looseFace(FaceType.FURNACE).getItem()) == 1, "furnace face should drop");
		t.assertTrue(dropped(t, Items.COAL) == 7, "what was in the furnace should drop");
		t.succeed();
	}

	@Test
	public void facesDropWhenAPistonPushesTheirBlock(Bench t) {
		t.setBlock(A, Blocks.PISTON.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.EAST));
		BlockPos wall = A.east();
		t.setBlock(wall, Blocks.STONE);
		stick(t, wall, Direction.UP, FaceType.SLIME);
		stick(t, wall, Direction.SOUTH, FaceType.FURNACE);
		furnace(t, wall, Direction.SOUTH).setItem(1, new ItemStack(Items.COAL, 7));
		t.setBlock(A.west(), Blocks.REDSTONE_BLOCK);
		t.runAfterDelay(20, () -> {
			t.assertBlockPresent(Blocks.STONE, wall.east());
			for (BlockPos pos : List.of(wall, wall.east())) {
				t.assertTrue(at(t, pos, Direction.UP) == null && at(t, pos, Direction.SOUTH) == null, "no face should be left at " + pos);
			}
			t.assertTrue(dropped(t, ModContent.looseFace(FaceType.SLIME).getItem()) == 1, "slime face should drop");
			t.assertTrue(dropped(t, ModContent.looseFace(FaceType.FURNACE).getItem()) == 1, "furnace face should drop");
			t.assertTrue(dropped(t, Items.COAL) == 7, "what was in the furnace should drop");
			t.succeed();
		});
	}

	@Test
	public void nothingPeelsOrSticksInAdventureMode(Bench t) {
		t.setBlock(A, Blocks.FURNACE);
		t.setBlock(B, Blocks.STONE);
		ServerPlayer player = player(t, new ItemStack(ModContent.PEELER));
		player.setGameMode(GameType.ADVENTURE);
		click(t, player, A, Direction.NORTH);
		t.assertBlockPresent(Blocks.FURNACE, A);
		t.assertTrue(HeldFace.block(player.getMainHandItem()) == null, "nothing should come off");
		player.setItemInHand(InteractionHand.MAIN_HAND, ModContent.looseFace(FaceType.SLIME));
		click(t, player, B, Direction.UP);
		t.assertTrue(at(t, B, Direction.UP) == null && player.getMainHandItem().getCount() == 1, "nothing should stick");
		player.discard();
		t.succeed();
	}

	@Test
	public void facesSurviveSaving(Bench t) {
		t.setBlock(A, Blocks.STONE);
		stick(t, A, Direction.UP, FaceType.ICE);
		stick(t, A, Direction.WEST, FaceType.FURNACE);
		furnace(t, A, Direction.WEST).setItem(0, new ItemStack(Items.RAW_GOLD, 9));

		BlockPos pos = t.absolutePos(A);
		DynamicOps<Tag> ops = Game.ops(t.getLevel());
		ChunkFaces live = ChunkFaces.of(t.getLevel().getChunkAt(pos));
		Tag saved = Game.ok(ChunkFaces.CODEC.encodeStart(ops, live));
		ChunkFaces loaded = Game.ok(ChunkFaces.CODEC.parse(ops, saved));
		t.assertTrue(loaded.at(pos).get(Direction.UP).type() == FaceType.ICE, "ice should load");
		StuckFace furnace = loaded.at(pos).get(Direction.WEST);
		t.assertTrue(furnace.type() == FaceType.FURNACE, "furnace should load");
		// Saving again before the furnace has been started must not lose what is inside.
		t.assertTrue(Game.ok(ChunkFaces.CODEC.encodeStart(ops, loaded)).toString().contains("raw_gold"), "contents should survive");
		t.succeed();
	}

	//? if >=1.21 {
	/** Copied from a world saved by version 0.4.0. */
	private static final String FROM_0_4_0 = """
		[{side: "north", face: {type: "glass"}, pos: [I; -2, -58, 9]},
		{side: "north", face: {furnace: {CookTime: 148s, BurnTime: 653s, Items: [{count: 12, Slot: 0b, id: "minecraft:raw_iron"},
		{count: 3, Slot: 1b, id: "minecraft:coal"}, {count: 4, Slot: 2b, id: "minecraft:iron_ingot"}], CookTimeTotal: 200s,
		RecipesUsed: {"minecraft:iron_ingot_from_smelting_raw_iron": 4}}, type: "furnace"}, pos: [I; -4, -58, 9]}]""";

	@Test
	public void facesFromOlderVersionsLoad(Bench t) throws Exception {
		Tag old = Game.parse("{faces: " + FROM_0_4_0 + "}").get("faces");
		DynamicOps<Tag> ops = Game.ops(t.getLevel());
		ChunkFaces loaded = Game.ok(ChunkFaces.CODEC.parse(ops, old));
		t.assertTrue(loaded.at(new BlockPos(-2, -58, 9)).get(Direction.NORTH).type() == FaceType.GLASS, "glass should load");
		String saved = Game.ok(ChunkFaces.CODEC.encodeStart(ops, loaded)).toString();
		t.assertTrue(saved.contains("raw_iron") && saved.contains("BurnTime:653s"), "the furnace should keep its contents and its fire: " + saved);
		t.succeed();
	}
	//?}
}
