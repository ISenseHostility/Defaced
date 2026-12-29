package skindeep.test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import skindeep.MobFace;
import skindeep.ModContent;
import skindeep.blank.Faceless;
import skindeep.blank.PlayerFaceItem;
import skindeep.blank.TheBlank;

public class BlankTests implements FabricGameTest {
	private static ServerPlayer player(GameTestHelper t, int x, int z) {
		floor(t);
		ServerPlayer player = join(t);
		player.setGameMode(GameType.SURVIVAL);
		// So that a golem doesn't end the test early.
		player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, -1, 4));
		player.moveTo(Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(x, 2, z))));
		return player;
	}

	/** Vanilla's mock player always says it is in creative mode, so mobs wouldn't run from it or keep after it. This one doesn't. */
	private static ServerPlayer join(GameTestHelper t) {
		MinecraftServer server = t.getLevel().getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "survivor"), false);
		ServerPlayer player = new ServerPlayer(server, t.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		return player;
	}

	private static void floor(GameTestHelper t) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> t.setBlock(pos, Blocks.STONE));
	}

	/** Vanilla makes players untouchable for three seconds after they join. */
	private static void onceTouchable(GameTestHelper t, Runnable test) {
		t.runAfterDelay(70, test);
	}

	private static TheBlank statue(GameTestHelper t, int x, int z) {
		TheBlank blank = t.spawn(ModContent.THE_BLANK, x, 2, z);
		blank.setNoAi(true);
		return blank;
	}

	private static void click(ServerPlayer player, Mob mob, ItemStack held) {
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		UseEntityCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, mob, null);
	}

	private static void use(ServerPlayer player, ItemStack held) {
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		held.use(player.level(), player, InteractionHand.MAIN_HAND);
	}

	// ---- taking faces ----

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void aTouchTakesYourFace(GameTestHelper t) {
		ServerPlayer player = player(t, 3, 3);
		onceTouchable(t, () -> {
			TheBlank blank = statue(t, 3, 4), other = statue(t, 3, 2);
			t.assertTrue(blank.wants(player), "it should want the player's face");
			blank.setTarget(player);
			blank.doHurtTarget(player);
			t.assertTrue(Faceless.is(player), "the player should lose their face");
			t.assertTrue(PlayerFaceItem.belongsTo(blank.face(), player), "and the Blank should be wearing it");
			t.assertTrue(blank.getTarget() == null && !blank.wants(player), "one face is enough for it");
			t.assertTrue(blank.hasEffect(MobEffects.GLOWING), "the thief should be easy to spot");
			t.assertTrue(!other.wants(player), "there is nothing left for the next one");
			Faceless.restore(player);
			t.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void aWornFaceIsTakenFirst(GameTestHelper t) {
		ServerPlayer player = player(t, 3, 3);
		onceTouchable(t, () -> {
			player.setItemSlot(EquipmentSlot.HEAD, ModContent.looseFace(MobFace.CREEPER));
			TheBlank blank = statue(t, 3, 4), other = statue(t, 3, 2);
			blank.doHurtTarget(player);
			t.assertTrue(!Faceless.is(player), "the player should keep their own face");
			t.assertTrue(blank.face().is(ModContent.looseFace(MobFace.CREEPER).getItem()), "the Blank should be wearing the creeper face");
			t.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "and the player shouldn't");
			blank.doHurtTarget(player);
			t.assertTrue(!Faceless.is(player), "a Blank with a face shouldn't take another");

			player.invulnerableTime = 0;
			other.doHurtTarget(player);
			t.assertTrue(Faceless.is(player), "but the next Blank gets the real one");
			Faceless.restore(player);
			t.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300, batch = "blankHunts")
	public void itHuntsThenRuns(GameTestHelper t) {
		ServerPlayer player = player(t, 1, 1);
		TheBlank blank = t.spawn(ModContent.THE_BLANK, 6, 2, 6);
		int[] stolenAt = {-1};
		t.onEachTick(() -> {
			if (stolenAt[0] < 0 && Faceless.is(player)) {
				stolenAt[0] = (int) t.getTick();
			}
		});
		t.succeedWhen(() -> {
			t.assertTrue(stolenAt[0] >= 0, "it should walk up and take the player's face");
			// Test arenas have invisible walls eight blocks apart. The demo checks how far it gets in the open.
			t.assertTrue(blank.distanceTo(player) > 5, "and then get away, but it is " + blank.distanceTo(player) + " blocks off");
			blank.discard();
			Faceless.restore(player);
		});
	}

	// ---- getting them back ----

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void killingItGivesTheFaceBack(GameTestHelper t) {
		ServerPlayer player = player(t, 3, 3), stranger = player(t, 6, 6);
		onceTouchable(t, () -> {
			TheBlank blank = statue(t, 3, 4);
			blank.doHurtTarget(player);
			// Even when mobs drop nothing else.
			GameRules.BooleanValue loot = t.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBLOOT);
			loot.set(false, t.getLevel().getServer());
			blank.hurt(t.getLevel().damageSources().playerAttack(player), 100);
			loot.set(true, t.getLevel().getServer());

			List<ItemEntity> drops = t.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(blank.blockPosition()).inflate(3), item -> item.getItem().is(ModContent.PLAYER_FACE));
			t.assertTrue(drops.size() == 1 && PlayerFaceItem.belongsTo(drops.getFirst().getItem(), player), "the face should drop, once");
			t.assertTrue(drops.getFirst().fireImmune(), "and not burn up");
			ItemStack face = drops.getFirst().getItem().copy();
			drops.getFirst().discard();

			stranger.setAttached(ModContent.FACELESS, true);
			use(stranger, face);
			t.assertTrue(Faceless.is(stranger) && !face.isEmpty(), "nobody else should be able to use it");
			stranger.removeAttached(ModContent.FACELESS);
			use(player, face);
			t.assertTrue(!Faceless.is(player) && face.isEmpty(), "its owner should");
			ItemStack spare = PlayerFaceItem.of(player);
			use(player, spare);
			t.assertTrue(!spare.isEmpty(), "one face at a time");
			t.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void itCanBePeeledAndFed(GameTestHelper t) {
		ServerPlayer player = player(t, 3, 3);
		onceTouchable(t, () -> {
			TheBlank blank = statue(t, 3, 4);
			ItemStack peeler = new ItemStack(ModContent.PEELER);
			blank.doHurtTarget(player);
			click(player, blank, peeler);
			int slot = player.getInventory().findSlotMatchingItem(PlayerFaceItem.of(player));
			t.assertTrue(slot >= 0 && !blank.hasFace(), "peeling it should give the player's face back");
			use(player, player.getInventory().removeItemNoUpdate(slot));
			t.assertTrue(!Faceless.is(player) && !blank.wants(player), "it should leave the player alone for a moment");

			ItemStack mask = ModContent.looseFace(MobFace.ZOMBIE);
			click(player, blank, mask);
			t.assertTrue(blank.hasFace() && mask.isEmpty(), "it should take a face it is given");
			peeler.set(ModContent.HELD_MOB_FACE, MobFace.SPIDER);
			click(player, blank, peeler);
			t.assertTrue(peeler.has(ModContent.HELD_MOB_FACE), "but not a second one");
			blank.peel();
			click(player, blank, peeler);
			t.assertTrue(!peeler.has(ModContent.HELD_MOB_FACE) && blank.face().is(ModContent.looseFace(MobFace.SPIDER).getItem()), "it should take one from a Peeler too");
			t.succeed();
		});
	}

	// ---- being a stranger ----

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400, batch = "turning")
	public void petsAndGolemsTurnOnTheFacelessAndCalmDown(GameTestHelper t) {
		ServerPlayer player = player(t, 3, 3);
		Wolf wolf = t.spawn(EntityType.WOLF, 6, 2, 6), sitting = t.spawn(EntityType.WOLF, 1, 2, 6), strangers = t.spawn(EntityType.WOLF, 6, 2, 1);
		Cat cat = t.spawn(EntityType.CAT, 6, 2, 3);
		IronGolem built = t.spawn(EntityType.IRON_GOLEM, 1, 2, 1), village = t.spawn(EntityType.IRON_GOLEM, 3, 2, 6);
		built.setPlayerCreated(true);
		wolf.tame(player);
		sitting.tame(player);
		sitting.setOrderedToSit(true);
		cat.tame(player);
		strangers.tame(player(t, 7, 7));
		List<Mob> turning = List.of(wolf, cat, built, village), staying = List.of(sitting, strangers);

		t.runAfterDelay(70, () -> {
			t.assertTrue(turning.stream().noneMatch(mob -> mob.getTarget() == player), "nobody should mind a player with a face");
			TheBlank blank = statue(t, 3, 4);
			blank.doHurtTarget(player);
			blank.discard();
			t.assertTrue(!wolf.isOwnedBy(player) && wolf.unableToMoveToOwner(), "pets shouldn't obey or follow a stranger");
		});
		t.runAfterDelay(170, () -> {
			for (Mob mob : turning) {
				t.assertTrue(mob.getTarget() == player, mob.getName().getString() + " should turn on the player");
			}
			t.assertTrue(staying.stream().noneMatch(mob -> mob.getTarget() == player), "sitting pets and other people's shouldn't");
			t.assertTrue(village.isAngryAt(player) && built.isAngryAt(player) && wolf.isAngryAt(player), "vanilla grudges should have started, or this proves nothing");
			Faceless.restore(player);
		});
		t.runAfterDelay(176, () -> t.assertTrue(turning.stream().noneMatch(mob -> mob.getTarget() == player), "everyone should stop at once"));
		t.runAfterDelay(300, () -> {
			t.assertTrue(turning.stream().noneMatch(mob -> mob.getTarget() == player), "and not start again");
			t.assertTrue(!village.isAngryAt(player) && !wolf.isAngryAt(player), "there should be no grudges");
			t.assertTrue(wolf.isOwnedBy(player) && !wolf.unableToMoveToOwner(), "and the wolf should be theirs again");
			turning.forEach(Mob::discard);
			staying.forEach(Mob::discard);
			t.succeed();
		});
	}

	// ---- not losing track of a face ----

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void aThiefIsKeptAndRemembered(GameTestHelper t) {
		ServerPlayer player = player(t, 3, 3);
		onceTouchable(t, () -> {
			TheBlank blank = statue(t, 3, 4), empty = statue(t, 5, 5);
			blank.doHurtTarget(player);
			Faceless.restore(player);
			t.assertTrue(blank.requiresCustomPersistence() && !empty.requiresCustomPersistence(), "only a thief should be kept from despawning");

			CompoundTag saved = blank.saveWithoutId(new CompoundTag());
			TheBlank loaded = ModContent.THE_BLANK.create(t.getLevel());
			loaded.load(saved);
			t.assertTrue(PlayerFaceItem.belongsTo(loaded.face(), player), "it should still have the face after loading");

			MinecraftServer server = t.getLevel().getServer();
			server.setDifficulty(Difficulty.PEACEFUL, true);
			blank.checkDespawn();
			server.setDifficulty(Difficulty.NORMAL, true);
			t.assertTrue(blank.isRemoved(), "peaceful should remove it");
			t.assertItemEntityPresent(ModContent.PLAYER_FACE, new BlockPos(3, 2, 4), 2);
			t.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void itSpawnsWhereZombiesDo(GameTestHelper t) {
		t.assertTrue(spawnsIn(t, Biomes.PLAINS) && spawnsIn(t, Biomes.DESERT) && spawnsIn(t, Biomes.DRIPSTONE_CAVES), "should spawn in ordinary biomes");
		t.assertTrue(!spawnsIn(t, Biomes.MUSHROOM_FIELDS) && !spawnsIn(t, Biomes.DEEP_DARK) && !spawnsIn(t, Biomes.NETHER_WASTES), "but not in safe ones or other dimensions");
		t.assertTrue(SpawnPlacements.getPlacementType(ModContent.THE_BLANK) == SpawnPlacementTypes.ON_GROUND, "should spawn on the ground");
		t.succeed();
	}

	private static boolean spawnsIn(GameTestHelper t, ResourceKey<Biome> biome) {
		return t.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(biome).getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()
			.anyMatch(spawner -> spawner.type == ModContent.THE_BLANK);
	}
}
