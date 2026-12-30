package defaced.test;

import defaced.Compat;
import defaced.FaceInteractions;
import defaced.FaceOwner;
import defaced.HeldFace;
import defaced.MobFace;
import defaced.ModContent;
import defaced.OldName;
import defaced.blank.Faceless;
import defaced.blank.PlayerFaceItem;
import defaced.blank.TheBlank;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class BlankTests {
	private static ServerPlayer player(Bench t, int x, int z) {
		floor(t);
		ServerPlayer player = t.join();
		// So that a golem doesn't end the test early.
		player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, -1, 4));
		Game.move(player, Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(x, 2, z))));
		return player;
	}

	private static void floor(Bench t) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> t.setBlock(pos, Blocks.STONE));
	}

	/** Vanilla makes players untouchable for three seconds after they join. */
	private static void onceTouchable(Bench t, Runnable test) {
		t.runAfterDelay(70, test);
	}

	private static TheBlank statue(Bench t, int x, int z) {
		TheBlank blank = t.spawn(ModContent.THE_BLANK, x, 2, z);
		blank.setNoAi(true);
		return blank;
	}

	private static void click(ServerPlayer player, Mob mob, ItemStack held) {
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		FaceInteractions.onUseEntity(player, player.level(), InteractionHand.MAIN_HAND, mob);
	}

	private static void use(ServerPlayer player, ItemStack held) {
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		held.use(player.level(), player, InteractionHand.MAIN_HAND);
	}

	// ---- taking faces ----

	@Test(ticks = 200)
	public void aTouchTakesYourFace(Bench t) {
		ServerPlayer player = player(t, 3, 3);
		onceTouchable(t, () -> {
			TheBlank blank = statue(t, 3, 4), other = statue(t, 3, 2);
			t.assertTrue(blank.wants(player), "it should want the player's face");
			blank.setTarget(player);
			Game.attack(blank, player);
			t.assertTrue(Faceless.is(player), "the player should lose their face");
			t.assertTrue(PlayerFaceItem.belongsTo(blank.face(), player), "and the Blank should be wearing it");
			t.assertTrue(blank.getTarget() == null && !blank.wants(player), "one face is enough for it");
			t.assertTrue(blank.hasEffect(MobEffects.GLOWING), "the thief should be easy to spot");
			t.assertTrue(!other.wants(player), "there is nothing left for the next one");
			Faceless.restore(player);
			t.succeed();
		});
	}

	@Test(ticks = 200)
	public void aWornFaceIsTakenFirst(Bench t) {
		ServerPlayer player = player(t, 3, 3);
		onceTouchable(t, () -> {
			player.setItemSlot(EquipmentSlot.HEAD, ModContent.looseFace(MobFace.CREEPER));
			TheBlank blank = statue(t, 3, 4), other = statue(t, 3, 2);
			Game.attack(blank, player);
			t.assertTrue(!Faceless.is(player), "the player should keep their own face");
			t.assertTrue(blank.face().is(ModContent.looseFace(MobFace.CREEPER).getItem()), "the Blank should be wearing the creeper face");
			t.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "and the player shouldn't");
			Game.attack(blank, player);
			t.assertTrue(!Faceless.is(player), "a Blank with a face shouldn't take another");

			Game.makeTouchable(player);
			Game.attack(other, player);
			t.assertTrue(Faceless.is(player), "but the next Blank gets the real one");
			Faceless.restore(player);
			t.succeed();
		});
	}

	/** It picks places to run to at random, and few of them are inside the walls, so it can take some time to find one. */
	@Test(ticks = 800)
	public void itHuntsThenRuns(Bench t) {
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
			// There are invisible walls eight blocks apart. The demo checks how far it gets in the open.
			t.assertTrue(blank.distanceTo(player) > 4, "and then get away, but it is " + blank.distanceTo(player) + " blocks off");
			blank.discard();
			Faceless.restore(player);
		});
	}

	// ---- getting them back ----

	@Test(ticks = 200)
	public void killingItGivesTheFaceBack(Bench t) {
		ServerPlayer player = player(t, 3, 3), stranger = player(t, 6, 6);
		onceTouchable(t, () -> {
			TheBlank blank = statue(t, 3, 4);
			Game.attack(blank, player);
			// Even when mobs drop nothing else.
			Game.setMobLoot(t.getLevel(), false);
			Game.hurt(blank, t.getLevel().damageSources().playerAttack(player), 100);
			Game.setMobLoot(t.getLevel(), true);

			List<ItemEntity> drops = t.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(blank.blockPosition()).inflate(3), item -> item.getItem().is(ModContent.PLAYER_FACE));
			t.assertTrue(drops.size() == 1 && PlayerFaceItem.belongsTo(drops.get(0).getItem(), player), "the face should drop, once");
			t.assertTrue(drops.get(0).fireImmune(), "and not burn up");
			ItemStack face = drops.get(0).getItem().copy();
			drops.get(0).discard();

			FaceOwner.change(stranger, null, true);
			use(stranger, face);
			t.assertTrue(Faceless.is(stranger) && !face.isEmpty(), "nobody else should be able to use it");
			FaceOwner.change(stranger, null, false);
			use(player, face);
			t.assertTrue(!Faceless.is(player) && face.isEmpty(), "its owner should");
			ItemStack spare = PlayerFaceItem.of(player);
			use(player, spare);
			t.assertTrue(!spare.isEmpty(), "one face at a time");
			t.succeed();
		});
	}

	@Test(ticks = 200)
	public void itCanBePeeledAndFed(Bench t) {
		ServerPlayer player = player(t, 3, 3);
		onceTouchable(t, () -> {
			TheBlank blank = statue(t, 3, 4);
			ItemStack peeler = new ItemStack(ModContent.PEELER);
			Game.attack(blank, player);
			click(player, blank, peeler);
			int slot = player.getInventory().findSlotMatchingItem(PlayerFaceItem.of(player));
			t.assertTrue(slot >= 0 && !blank.hasFace(), "peeling it should give the player's face back");
			use(player, player.getInventory().removeItemNoUpdate(slot));
			t.assertTrue(!Faceless.is(player) && !blank.wants(player), "it should leave the player alone for a moment");

			ItemStack mask = ModContent.looseFace(MobFace.ZOMBIE);
			click(player, blank, mask);
			t.assertTrue(blank.hasFace() && mask.isEmpty(), "it should take a face it is given");
			HeldFace.set(peeler, MobFace.SPIDER);
			click(player, blank, peeler);
			t.assertTrue(HeldFace.mob(peeler) != null, "but not a second one");
			blank.peel();
			click(player, blank, peeler);
			t.assertTrue(HeldFace.mob(peeler) == null && blank.face().is(ModContent.looseFace(MobFace.SPIDER).getItem()), "it should take one from a Peeler too");
			t.succeed();
		});
	}

	// ---- being a stranger ----

	@Test(ticks = 400)
	public void petsAndGolemsTurnOnTheFacelessAndCalmDown(Bench t) {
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
			Game.attack(blank, player);
			blank.discard();
			t.assertTrue(!wolf.isOwnedBy(player) && Game.staysBehind(wolf), "pets shouldn't obey or follow a stranger");
		});
		t.runAfterDelay(170, () -> {
			for (Mob mob : turning) {
				t.assertTrue(mob.getTarget() == player, mob.getName().getString() + " should turn on the player");
			}
			t.assertTrue(staying.stream().noneMatch(mob -> mob.getTarget() == player), "sitting pets and other people's shouldn't");
			t.assertTrue(Game.isAngryAt(village, player) && Game.isAngryAt(built, player) && Game.isAngryAt(wolf, player), "vanilla grudges should have started, or this proves nothing");
			Faceless.restore(player);
		});
		t.runAfterDelay(176, () -> t.assertTrue(turning.stream().noneMatch(mob -> mob.getTarget() == player), "everyone should stop at once"));
		t.runAfterDelay(300, () -> {
			t.assertTrue(turning.stream().noneMatch(mob -> mob.getTarget() == player), "and not start again");
			t.assertTrue(!Game.isAngryAt(village, player) && !Game.isAngryAt(wolf, player), "there should be no grudges");
			t.assertTrue(wolf.isOwnedBy(player) && !Game.staysBehind(wolf), "and the wolf should be theirs again");
			turning.forEach(Mob::discard);
			staying.forEach(Mob::discard);
			t.succeed();
		});
	}

	// ---- not losing track of a face ----

	@Test(ticks = 200)
	public void aThiefIsKeptAndRemembered(Bench t) {
		ServerPlayer player = player(t, 3, 3);
		onceTouchable(t, () -> {
			TheBlank blank = statue(t, 3, 4), empty = statue(t, 5, 5);
			Game.attack(blank, player);
			Faceless.restore(player);
			t.assertTrue(blank.requiresCustomPersistence() && !empty.requiresCustomPersistence(), "only a thief should be kept from despawning");

			TheBlank loaded = Game.create(ModContent.THE_BLANK, t.getLevel());
			Game.load(loaded, Game.save(blank));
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

	//? if >=1.21 {
	private static final String WORN_ON_1_20_1 = """
		{"defaced:data_version": 3465, ArmorItems: [{}, {}, {}, {id: "defaced:player_face", Count: 1b, tag: {SkullOwner: {Id: [I; 1, 2, 3, 4], Name: "Someone"}}}]}""";
	/** On 1.21.1, that is, before other versions of the game were supported. */
	private static final String WORN_IN_0_5_0 = """
		{ArmorItems: [{}, {}, {}, {id: "defaced:player_face", count: 1, components: {"minecraft:profile": {id: [I; 1, 2, 3, 4], name: "Someone"}}}]}""";

	@Test
	public void aThiefFromAnOlderVersionStillHasTheFace(Bench t) throws Exception {
		for (String saved : List.of(WORN_ON_1_20_1, WORN_IN_0_5_0)) {
			TheBlank loaded = Game.create(ModContent.THE_BLANK, t.getLevel());
			Game.load(loaded, Game.parse(saved));
			var owner = PlayerFaceItem.owner(loaded.face());
			t.assertTrue(owner != null && Compat.id(owner).equals(new java.util.UUID(1L << 32 | 2, 3L << 32 | 4)) && Compat.name(owner).equals("Someone"),
				"it should know whose face it has: " + loaded.face() + " of " + owner);
		}
		t.succeed();
	}
	//?}

	@Test
	public void namesFromWhenItWasSkinDeepAreReplaced(Bench t) throws Exception {
		String now = """
			{"defaced:faces": [{pos: [I; 1, 2, 3]}], "defaced:data_version": 3955, sections: [{palette: [{Name: "minecraft:stone"}, {Name: "defaced:blank_block"}]}],
			Items: [{id: "defaced:peeler", components: {"defaced:held_face": "glass"}}, {id: "minecraft:barrel", inside: [[{id: "defaced:honey_face"}]]}],
			names: ["defaced:peeler", "minecraft:stone"], numbers: [1, 2, 3]}""";
		t.assertTrue(OldName.replaceIn(Game.parse(now.replace("defaced:", "skindeep:"))).equals(Game.parse(now)), "all names should be new, however deep");
		String others = "{\"skindeeper:thing\": \"skindeeper:thing\", note: \"not skindeep:this\", skindeep: \"skindeep\"}";
		t.assertTrue(OldName.replaceIn(Game.parse(others)).equals(Game.parse(others)), "anything else should be left alone");
		t.succeed();
	}

	@Test
	public void itSpawnsWhereZombiesDo(Bench t) {
		t.assertTrue(spawnsIn(t, Biomes.PLAINS) && spawnsIn(t, Biomes.DESERT) && spawnsIn(t, Biomes.DRIPSTONE_CAVES), "should spawn in ordinary biomes");
		t.assertTrue(!spawnsIn(t, Biomes.MUSHROOM_FIELDS) && !spawnsIn(t, Biomes.DEEP_DARK) && !spawnsIn(t, Biomes.NETHER_WASTES), "but not in safe ones or other dimensions");
		t.assertTrue(SpawnPlacements.getPlacementType(ModContent.THE_BLANK) == TheBlank.PLACEMENT, "should spawn on the ground");
		t.succeed();
	}

	private static boolean spawnsIn(Bench t, ResourceKey<Biome> biome) {
		var registries = t.getLevel().registryAccess();
		//? if >=26.4 {
		/*var monsters = registries.lookupOrThrow(Registries.BIOME).getValueOrThrow(biome).getAttributes()
			.applyModifier(net.minecraft.world.attribute.EnvironmentAttributes.NATURAL_MOB_SPAWNS, net.minecraft.world.level.biome.MobSpawnSettings.EMPTY).getMobsToSpawn(MobCategory.MONSTER);
		*///?} elif >=26 {
		/*var monsters = registries.lookupOrThrow(Registries.BIOME).getValueOrThrow(biome).getMobSettings().getMobs(MobCategory.MONSTER);
		*///?} else {
		var monsters = registries.registryOrThrow(Registries.BIOME).getOrThrow(biome).getMobSettings().getMobs(MobCategory.MONSTER);
		//?}
		//? if forge
		/*monsters = net.minecraftforge.event.ForgeEventFactory.getPotentialSpawns(t.getLevel(), MobCategory.MONSTER, net.minecraft.core.BlockPos.ZERO, monsters);*/
		return monsters.unwrap().stream().anyMatch(spawner -> spawner./*? if >=26 {*//*value().type()*//*?} else {*/type/*?}*/ == ModContent.THE_BLANK);
	}
}
