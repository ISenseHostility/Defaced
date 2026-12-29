package skindeep.test;

import com.mojang.serialization.DynamicOps;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import skindeep.ChunkFaces;
import skindeep.FaceType;
import skindeep.Faces;
import skindeep.ModContent;
import skindeep.StuckFace;
import skindeep.furnace.FaceFurnace;

public class FaceTests implements FabricGameTest {
	private static final BlockPos A = new BlockPos(2, 1, 2);
	private static final BlockPos B = new BlockPos(5, 1, 5);

	// ---- helpers ----

	private static FaceType peel(GameTestHelper t, BlockPos pos, Direction side) {
		return Faces.peel(t.getLevel(), t.absolutePos(pos), side);
	}

	private static boolean stick(GameTestHelper t, BlockPos pos, Direction side, FaceType type) {
		return Faces.stick(t.getLevel(), t.absolutePos(pos), side, type);
	}

	private static FaceType at(GameTestHelper t, BlockPos pos, Direction side) {
		return Faces.get(t.getLevel(), t.absolutePos(pos), side);
	}

	private static FaceFurnace furnace(GameTestHelper t, BlockPos pos, Direction side) {
		return (FaceFurnace) Faces.getStuck(t.getLevel(), t.absolutePos(pos), side).container();
	}

	private static int dropped(GameTestHelper t, Item item) {
		AABB area = new AABB(t.absolutePos(BlockPos.ZERO)).inflate(9);
		return t.getLevel().getEntitiesOfClass(ItemEntity.class, area, e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
	}

	private static void floor(GameTestHelper t, Block block) {
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				t.setBlock(x, 1, z, block);
			}
		}
	}

	private static ServerPlayer player(GameTestHelper t, ItemStack held) {
		ServerPlayer player = t.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.moveTo(Vec3.atCenterOf(t.absolutePos(new BlockPos(3, 2, 3))));
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		return player;
	}

	private static void click(GameTestHelper t, ServerPlayer player, BlockPos pos, Direction side) {
		BlockPos at = t.absolutePos(pos);
		player.gameMode.useItemOn(player, t.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(at).relative(side, 0.5), side, at, false));
	}

	// ---- peeling ----

	@GameTest(template = EMPTY_STRUCTURE)
	public void peeledFurnaceGoesBlankAndComesBackWithItsContents(GameTestHelper t) {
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

	@GameTest(template = EMPTY_STRUCTURE)
	public void everyFaceCanBePeeledStuckAndTakenBack(GameTestHelper t) {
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

	@GameTest(template = EMPTY_STRUCTURE)
	public void breakingABlankBlockCannotDuplicateIt(GameTestHelper t) {
		t.setBlock(A, Blocks.FURNACE);
		t.<AbstractFurnaceBlockEntity>getBlockEntity(A).setItem(0, new ItemStack(Items.RAW_IRON, 3));
		peel(t, A, Direction.NORTH);
		t.getLevel().destroyBlock(t.absolutePos(A), true);
		t.assertTrue(dropped(t, Items.FURNACE) == 0, "the furnace must not drop: its face is still out there");
		t.assertTrue(dropped(t, Items.RAW_IRON) == 3, "what was inside should drop");
		t.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void facesOnlyStickToFullBlocks(GameTestHelper t) {
		for (Block block : List.of(Blocks.STONE_SLAB, Blocks.CHEST, Blocks.OAK_FENCE, Blocks.TORCH)) {
			t.setBlock(A, block);
			t.assertTrue(!stick(t, A, Direction.UP, FaceType.SLIME), "should not stick to " + block);
		}
		t.succeed();
	}

	// ---- the player's side of it ----

	@GameTest(template = EMPTY_STRUCTURE)
	public void peelerWorksByRightClicking(GameTestHelper t) {
		t.setBlock(A, Blocks.FURNACE);
		t.setBlock(B, Blocks.DIRT);
		ServerPlayer player = player(t, new ItemStack(ModContent.PEELER));

		click(t, player, A, Direction.SOUTH);
		t.assertTrue(!player.getMainHandItem().has(ModContent.HELD_FACE), "wrong side: nothing should happen");
		click(t, player, A, Direction.NORTH);
		t.assertTrue(player.containerMenu == player.inventoryMenu, "peeling should not open the furnace");
		t.assertTrue(player.getMainHandItem().get(ModContent.HELD_FACE) == FaceType.FURNACE, "the face should be on the blade");

		click(t, player, B, Direction.UP);
		t.assertTrue(at(t, B, Direction.UP) == FaceType.FURNACE, "the face should be on the dirt");
		t.assertTrue(!player.getMainHandItem().has(ModContent.HELD_FACE), "the blade should be empty again");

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

	@GameTest(template = EMPTY_STRUCTURE)
	public void peelerCanBeCrafted(GameTestHelper t) {
		ItemStack iron = new ItemStack(Items.IRON_INGOT), stick = new ItemStack(Items.STICK), none = ItemStack.EMPTY;
		CraftingInput grid = CraftingInput.of(3, 3, List.of(none, none, iron, none, iron, none, stick, none, none));
		ItemStack made = t.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, t.getLevel())
			.map(recipe -> recipe.value().assemble(grid, t.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
		t.assertTrue(made.is(ModContent.PEELER), "two iron ingots and a stick should make a Peeler");
		t.succeed();
	}

	// ---- faces doing their job ----

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 2000)
	public void furnaceFaceSmeltsInADirtWall(GameTestHelper t) {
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

	@GameTest(template = EMPTY_STRUCTURE)
	public void slimeFaceBreaksAFallAndBounces(GameTestHelper t) {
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

	@GameTest(template = EMPTY_STRUCTURE)
	public void magmaFaceBurnsWhateverStandsOnIt(GameTestHelper t) {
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

	@GameTest(template = EMPTY_STRUCTURE)
	public void iceFaceIsSlippery(GameTestHelper t) {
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

	private static ItemEntity push(GameTestHelper t, double z) {
		Vec3 at = t.absoluteVec(new Vec3(1, 2, z));
		ItemEntity item = new ItemEntity(t.getLevel(), at.x, at.y, at.z, new ItemStack(Items.DIAMOND), 0.2, 0, 0);
		t.getLevel().addFreshEntity(item);
		return item;
	}

	/** Terrain is generated on other threads while the server waits for it. Waiting for the server there freezes the game. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void worldGenerationNeverWaitsForUs(GameTestHelper t) throws Exception {
		BlockPos pos = t.absolutePos(A);
		CompletableFuture.runAsync(() -> t.getLevel().onBlockStateChange(pos, Blocks.STONE.defaultBlockState(), Blocks.AIR.defaultBlockState()))
			.get(5, TimeUnit.SECONDS);
		t.succeed();
	}

	/**
	 * Vanilla saves a chunk straight after telling mods that it is unloading, so a mod that throws there loses what was built.
	 * The Nether has no furnace faces in it, which is what used to break. The saving demo checks the result in a real game.
	 */
	@GameTest(template = EMPTY_STRUCTURE)
	public void unloadingAChunkWithoutFacesIsHarmless(GameTestHelper t) {
		ServerLevel nether = t.getLevel().getServer().getLevel(Level.NETHER);
		ServerChunkEvents.CHUNK_UNLOAD.invoker().onChunkUnload(nether, nether.getChunk(500, 500));
		t.succeed();
	}

	// ---- losing the block behind, and saving ----

	@GameTest(template = EMPTY_STRUCTURE)
	public void facesDropWhenTheirBlockBreaks(GameTestHelper t) {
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

	@GameTest(template = EMPTY_STRUCTURE)
	public void facesSurviveSaving(GameTestHelper t) {
		t.setBlock(A, Blocks.STONE);
		stick(t, A, Direction.UP, FaceType.ICE);
		stick(t, A, Direction.WEST, FaceType.FURNACE);
		furnace(t, A, Direction.WEST).setItem(0, new ItemStack(Items.RAW_GOLD, 9));

		BlockPos pos = t.absolutePos(A);
		DynamicOps<Tag> ops = t.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		ChunkFaces live = t.getLevel().getChunkAt(pos).getAttached(ModContent.CHUNK_FACES);
		Tag saved = ChunkFaces.CODEC.encodeStart(ops, live).getOrThrow();
		ChunkFaces loaded = ChunkFaces.CODEC.parse(ops, saved).getOrThrow();
		t.assertTrue(loaded.at(pos).get(Direction.UP).type() == FaceType.ICE, "ice should load");
		StuckFace furnace = loaded.at(pos).get(Direction.WEST);
		t.assertTrue(furnace.type() == FaceType.FURNACE, "furnace should load");
		// Saving again before the furnace has been started must not lose what is inside.
		t.assertTrue(ChunkFaces.CODEC.encodeStart(ops, loaded).getOrThrow().toString().contains("raw_gold"), "contents should survive");
		t.succeed();
	}

	/** Copied from a world saved by version 0.4.0. */
	private static final String FROM_0_4_0 = """
		[{side: "north", face: {type: "glass"}, pos: [I; -2, -58, 9]},
		{side: "north", face: {furnace: {CookTime: 148s, BurnTime: 653s, Items: [{count: 12, Slot: 0b, id: "minecraft:raw_iron"},
		{count: 3, Slot: 1b, id: "minecraft:coal"}, {count: 4, Slot: 2b, id: "minecraft:iron_ingot"}], CookTimeTotal: 200s,
		RecipesUsed: {"minecraft:iron_ingot_from_smelting_raw_iron": 4}}, type: "furnace"}, pos: [I; -4, -58, 9]}]""";

	@GameTest(template = EMPTY_STRUCTURE)
	public void facesFromOlderVersionsLoad(GameTestHelper t) throws Exception {
		Tag old = TagParser.parseTag("{faces: " + FROM_0_4_0 + "}").get("faces");
		DynamicOps<Tag> ops = t.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
		ChunkFaces loaded = ChunkFaces.CODEC.parse(ops, old).getOrThrow();
		t.assertTrue(loaded.at(new BlockPos(-2, -58, 9)).get(Direction.NORTH).type() == FaceType.GLASS, "glass should load");
		String saved = ChunkFaces.CODEC.encodeStart(ops, loaded).getOrThrow().toString();
		t.assertTrue(saved.contains("raw_iron") && saved.contains("BurnTime:653s"), "the furnace should keep its contents and its fire: " + saved);
		t.succeed();
	}
}
