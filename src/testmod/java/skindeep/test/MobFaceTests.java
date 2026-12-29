package skindeep.test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import skindeep.FaceType;
import skindeep.MobFace;
import skindeep.MobFaces;
import skindeep.ModContent;

public class MobFaceTests implements FabricGameTest {
	private static ServerPlayer player(GameTestHelper t, ItemStack held) {
		ServerPlayer player = t.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		// So that a creeper doesn't end the test early, and mock players don't fall out of the world.
		player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, -1, 4));
		player.moveTo(Vec3.atBottomCenterOf(t.absolutePos(new BlockPos(3, 2, 3))));
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		return player;
	}

	private static void wear(ServerPlayer player, MobFace face) {
		player.setItemSlot(EquipmentSlot.HEAD, face == null ? ItemStack.EMPTY : ModContent.looseFace(face));
	}

	private static <T extends Mob> T mob(GameTestHelper t, EntityType<T> type, int x, int z) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				t.setBlock(x + dx, 1, z + dz, Blocks.STONE);
			}
		}
		T mob = t.spawn(type, x, 2, z);
		mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, -1));
		return mob;
	}

	/** What a right-click on a mob does on the server. The demo does it for real, through the network. */
	private static void click(ServerPlayer player, Mob mob) {
		UseEntityCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, mob, null);
	}

	// ---- peeling ----

	@GameTest(template = EMPTY_STRUCTURE)
	public void aPeeledMobIsBlind(GameTestHelper t) {
		Mob zombie = mob(t, EntityType.ZOMBIE, 5, 5);
		zombie.setNoAi(true);
		ServerPlayer player = player(t, ItemStack.EMPTY);
		TargetingConditions glance = TargetingConditions.forNonCombat().ignoreLineOfSight();
		zombie.setTarget(player);
		t.assertTrue(zombie.canAttack(player) && zombie.getTarget() == player && glance.test(zombie, player), "it should start out seeing the player");

		t.assertTrue(MobFaces.peel(zombie) == MobFace.ZOMBIE, "should give a zombie face");
		zombie.setTarget(player);
		t.assertTrue(!zombie.canAttack(player) && zombie.getTarget() == null, "without a face it should have no target");
		t.assertTrue(!glance.test(zombie, player), "it shouldn't turn to look at the player either");
		zombie.setLastHurtByMob(player);
		t.assertTrue(!zombie.canAttack(player), "even when hit");
		t.assertTrue(MobFaces.peel(zombie) == null, "it only has one face");

		t.assertTrue(!MobFaces.giveBack(zombie, MobFace.CREEPER), "another mob's face shouldn't fit");
		t.assertTrue(MobFaces.giveBack(zombie, MobFace.ZOMBIE), "its own face should");
		zombie.setTarget(player);
		t.assertTrue(zombie.canAttack(player) && zombie.getTarget() == player, "and it should see again");
		t.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void everyFaceComesOffItsOwnMob(GameTestHelper t) {
		for (MobFace face : MobFace.values()) {
			Mob mob = (Mob) t.spawn(face.mob(), 4, 2, 4);
			t.assertTrue(MobFaces.peel(mob) == face, "should be able to peel a " + face);
			t.assertTrue(face.fools(face.mob()), face + " should fool its own kind");
			mob.discard();
		}
		Mob pig = t.spawn(EntityType.PIG, 4, 2, 4);
		t.assertTrue(MobFaces.peel(pig) == null, "pigs aren't in the list");
		t.succeed();
	}

	/** The fuse remembers its own target and is updated every tick, so whether it goes out must not depend on timing. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "peelHissing")
	public void peelingAHissingCreeperPutsItOut(GameTestHelper t) {
		player(t, ItemStack.EMPTY);
		hissingStops(t, MobFaces::peel);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "maskHissing")
	public void puttingOnACreeperFacePutsHissingCreepersOut(GameTestHelper t) {
		ServerPlayer player = player(t, ItemStack.EMPTY);
		hissingStops(t, creeper -> wear(player, MobFace.CREEPER));
	}

	private static void hissingStops(GameTestHelper t, Consumer<Creeper> act) {
		List<Creeper> creepers = new ArrayList<>();
		// Two next to each other in age and id, so that one is on an odd tick and the other on an even one.
		creepers.add(mob(t, EntityType.CREEPER, 3, 5));
		creepers.add(mob(t, EntityType.CREEPER, 5, 3));
		for (int i = 0; i < 6; i++) {
			creepers.add(mob(t, EntityType.CREEPER, 4, 4));
		}
		t.runAfterDelay(14, () -> {
			long hissing = creepers.stream().filter(c -> c.getSwellDir() > 0).count();
			t.assertTrue(hissing >= 4, "creepers should be hissing at the player by now, but only " + hissing + " are");
			creepers.forEach(act);
		});
		t.runAfterDelay(90, () -> {
			long exploded = creepers.stream().filter(c -> !c.isAlive()).count();
			t.assertTrue(exploded == 0, exploded + " creepers exploded anyway");
			t.assertTrue(creepers.stream().allMatch(c -> c.getSwellDir() < 0), "some are still hissing");
			creepers.forEach(Creeper::discard);
			t.succeed();
		});
	}

	/** The goal drowned use to throw tridents follows its own note of the target for as long as it is walking somewhere. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void rangedAttackersStopFollowing(GameTestHelper t) {
		ServerPlayer player = player(t, ItemStack.EMPTY);
		Drowned drowned = mob(t, EntityType.DROWNED, 5, 5);
		t.runAfterDelay(10, () -> {
			RangedAttackGoal goal = new RangedAttackGoal(drowned, 1, 40, 10);
			drowned.setTarget(player);
			t.assertTrue(goal.canUse(), "should want to attack the player");
			drowned.setTarget(null);
			Vec3 corner = t.absoluteVec(new Vec3(4.5, 2, 4.5));
			drowned.getNavigation().moveTo(corner.x, corner.y, corner.z, 1);
			t.assertTrue(goal.canContinueToUse(), "vanilla should carry on while walking");
			MobFaces.peel(drowned);
			t.assertTrue(!goal.canContinueToUse(), "should give up without a face");
			t.succeed();
		});
	}

	// ---- wearing ----

	@GameTest(template = EMPTY_STRUCTURE)
	public void aFaceFoolsItsOwnKindOnly(GameTestHelper t) {
		ServerPlayer player = player(t, ItemStack.EMPTY);
		Mob creeper = mob(t, EntityType.CREEPER, 1, 1), zombie = mob(t, EntityType.ZOMBIE, 1, 6), husk = mob(t, EntityType.HUSK, 6, 1),
			enderman = mob(t, EntityType.ENDERMAN, 6, 6), wither = mob(t, EntityType.WITHER_SKELETON, 4, 6);
		List.of(creeper, zombie, husk, enderman, wither).forEach(m -> m.setNoAi(true));

		wear(player, MobFace.CREEPER);
		t.assertTrue(!creeper.canAttack(player), "creepers should be fooled by a creeper face");
		t.assertTrue(zombie.canAttack(player) && enderman.canAttack(player), "zombies and endermen shouldn't");
		wear(player, MobFace.ZOMBIE);
		t.assertTrue(!zombie.canAttack(player) && !husk.canAttack(player), "a zombie face should fool husks too");
		t.assertTrue(creeper.canAttack(player), "but not creepers");
		wear(player, MobFace.STRAY);
		t.assertTrue(!wither.canAttack(player), "a stray face should fool wither skeletons");
		wear(player, MobFace.ENDERMAN);
		t.assertTrue(!enderman.canAttack(player), "an enderman face should fool endermen");
		wear(player, null);
		t.assertTrue(creeper.canAttack(player) && zombie.canAttack(player), "nobody is fooled once it is off");
		t.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "staring")
	public void staringAtAnEndermanIsSafeInItsFace(GameTestHelper t) {
		ServerPlayer player = player(t, ItemStack.EMPTY);
		wear(player, MobFace.ENDERMAN);
		Mob enderman = mob(t, EntityType.ENDERMAN, 5, 5);
		t.onEachTick(() -> player.lookAt(EntityAnchorArgument.Anchor.EYES, enderman.getEyePosition()));
		t.runAfterDelay(60, () -> {
			t.assertTrue(enderman.getTarget() != player, "it shouldn't mind being stared at by one of its own");
			wear(player, null);
			t.succeedWhen(() -> {
				t.assertTrue(enderman.getTarget() == player, "it should mind once the face is off");
				enderman.discard();
			});
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200, batch = "hitting")
	public void hittingOneGivesYouAwayToThatOneOnly(GameTestHelper t) {
		ServerPlayer player = player(t, ItemStack.EMPTY);
		wear(player, MobFace.ZOMBIE);
		Mob hit = mob(t, EntityType.ZOMBIE, 5, 5), friend = mob(t, EntityType.ZOMBIE, 5, 2);
		// Not straight away: vanilla mobs don't notice being hit in the tick they spawn.
		t.runAfterDelay(5, () -> hit.hurt(t.getLevel().damageSources().playerAttack(player), 1));
		t.runAfterDelay(20, () -> {
			t.assertTrue(hit.getTarget() == player, "the one that was hit should fight back");
			t.assertTrue(friend.getTarget() != player, "its friend should still be fooled");
		});
		t.runAfterDelay(130, () -> {
			t.assertTrue(hit.getTarget() != player, "it should forget after a few seconds");
			hit.discard();
			friend.discard();
			t.succeed();
		});
	}

	// ---- the Peeler ----

	@GameTest(template = EMPTY_STRUCTURE)
	public void thePeelerCarriesOneFaceAtATime(GameTestHelper t) {
		ItemStack peeler = new ItemStack(ModContent.PEELER);
		ServerPlayer player = player(t, peeler);
		Mob creeper = mob(t, EntityType.CREEPER, 5, 5), zombie = mob(t, EntityType.ZOMBIE, 5, 2);
		creeper.setNoAi(true);
		zombie.setNoAi(true);

		click(player, creeper);
		t.assertTrue(peeler.get(ModContent.HELD_MOB_FACE) == MobFace.CREEPER && MobFaces.lost(creeper) == MobFace.CREEPER, "should peel the creeper");
		click(player, zombie);
		t.assertTrue(peeler.get(ModContent.HELD_MOB_FACE) == MobFace.CREEPER && MobFaces.lost(zombie) == null, "a loaded Peeler shouldn't peel");
		click(player, creeper);
		t.assertTrue(!peeler.has(ModContent.HELD_MOB_FACE) && MobFaces.lost(creeper) == null, "should give the face back");

		peeler.set(ModContent.HELD_FACE, FaceType.SLIME);
		click(player, zombie);
		t.assertTrue(peeler.get(ModContent.HELD_FACE) == FaceType.SLIME && MobFaces.lost(zombie) == null, "a block face shouldn't be lost on a mob");

		peeler.remove(ModContent.HELD_FACE);
		click(player, creeper);
		player.setShiftKeyDown(true);
		peeler.use(t.getLevel(), player, InteractionHand.MAIN_HAND);
		ItemStack face = ModContent.looseFace(MobFace.CREEPER);
		t.assertTrue(!peeler.has(ModContent.HELD_MOB_FACE) && player.getInventory().contains(face), "sneaking should take the face off the blade");

		player.setShiftKeyDown(false);
		player.setItemInHand(InteractionHand.MAIN_HAND, face);
		face.use(t.getLevel(), player, InteractionHand.MAIN_HAND);
		t.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(ModContent.looseFace(MobFace.CREEPER).getItem()),
			"using a face should put it on");
		t.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void aFaceInHandGoesBackOnItsMob(GameTestHelper t) {
		ItemStack face = ModContent.looseFace(MobFace.SPIDER);
		ServerPlayer player = player(t, face);
		Mob spider = mob(t, EntityType.SPIDER, 5, 5);
		MobFaces.peel(spider);
		click(player, spider);
		t.assertTrue(MobFaces.lost(spider) == null && face.isEmpty(), "the spider should have its face and the player shouldn't");
		t.succeed();
	}

	// ---- staying peeled ----

	@GameTest(template = EMPTY_STRUCTURE)
	public void losingAFaceIsRemembered(GameTestHelper t) {
		Mob creeper = mob(t, EntityType.CREEPER, 5, 5);
		MobFaces.peel(creeper);
		CompoundTag saved = creeper.saveWithoutId(new CompoundTag());
		Mob loaded = EntityType.CREEPER.create(t.getLevel());
		loaded.load(saved);
		t.assertTrue(MobFaces.lost(loaded) == MobFace.CREEPER, "a saved mob should stay faceless");

		// Otherwise freezing a peeled skeleton into a stray would give it a second face to peel.
		Mob skeleton = mob(t, EntityType.SKELETON, 2, 5);
		MobFaces.peel(skeleton);
		Mob stray = skeleton.convertTo(EntityType.STRAY, true);
		t.assertTrue(MobFaces.lost(stray) == MobFace.SKELETON, "a mob that turns into another should stay faceless");
		t.assertTrue(MobFaces.peel(stray) == null, "and not grow a new face");
		t.succeed();
	}
}
