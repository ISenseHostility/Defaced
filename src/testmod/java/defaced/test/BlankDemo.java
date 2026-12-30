package defaced.test;

import defaced.MobFace;
import defaced.ModContent;
import defaced.blank.Faceless;
import defaced.blank.PlayerFaceItem;
import defaced.blank.TheBlank;
import java.util.TreeMap;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Has the player's face stolen, then gets it back in every way there is. */
public class BlankDemo extends Script {
	private TheBlank blank;
	private Wolf wolf;
	private IronGolem golem;

	public BlankDemo() {
		super("blank");
	}

	@Override
	protected void script() {
		openFlatWorld();

		// 1. What one looks like: bare, with a creeper's face and with the player's.
		after(1, () -> onServer(level -> {
			level.getEntities(EntityType.SLIME, slime -> true).forEach(Slime::discard);
			blank(2.8, 8, 180, true);
			blank(0.5, 8, 180, true).putOn(ModContent.looseFace(MobFace.CREEPER));
			blank(-1.8, 8, 180, true).putOn(PlayerFaceItem.of(serverPlayer()));
		}));
		after(5, () -> stand(0.5, GROUND, 4, 0, 6));
		shoot("b1-three-blanks");

		// 2. Survival, and a live one eight blocks away.
		after(1, () -> onServer(level -> {
			level.getEntities(ModContent.THE_BLANK, any -> true).forEach(TheBlank::discard);
			serverPlayer().setGameMode(GameType.SURVIVAL);
		}));
		after(1, () -> stand(0.5, GROUND, 40.5, 0, 0));
		after(20, () -> onServer(level -> blank = blank(0.5, 48, 180, false)));
		after(12, () -> { });
		shoot("b2-it-comes-for-you");
		when("the Blank to take the player's face", 300, this::isFaceless, () -> { });
		// Where it was at each of its ticks. The server may tick more or less than once between two client ticks.
		TreeMap<Integer, Vec3> run = new TreeMap<>();
		after(3, () -> {
			check(isFaceless(), "a Blank walks up and takes the player's face");
			var seen = (TheBlank) client.level.getEntity(blank.getId());
			check(PlayerFaceItem.belongsTo(seen.face(), client.player), "and is seen wearing it");
			check(seen.isCurrentlyGlowing(), "with a glowing outline");
			check(serverPlayer().getHealth() >= 17, "losing a face barely hurts (health " + serverPlayer().getHealth() + ")");
		});
		// It may stand still for a while first, to choose where to run.
		when("the thief to get away", 400, () -> {
			onServer(level -> run.put(blank.tickCount, blank.position()));
			return run.size() > 35 && blank.distanceTo(serverPlayer()) > 8;
		}, () -> { });
		after(20, () -> {
			// Its best half second, because it may stop for a moment to choose where to run next.
			double speed = 0;
			for (int from : run.keySet()) {
				var to = run.ceilingEntry(from + 10);
				if (to != null) {
					speed = Math.max(speed, to.getValue().subtract(run.get(from)).horizontalDistance() / (to.getKey() - from) * 20);
				}
			}
			check(speed > 3.5 && speed < 5.3, String.format("it runs at %.1f blocks a second: walking is 4.3 and sprinting 5.6", speed));
			check(blank.distanceTo(serverPlayer()) > 8, String.format("and gets %.0f blocks away", blank.distanceTo(serverPlayer())));
			onServer(level -> blank.setNoAi(true));
		});
		shoot("b3-the-thief-gets-away");
		after(1, () -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		shoot("b4-player-without-a-face");

		// 3. A wolf and a golem that belong to the player.
		after(1, () -> {
			client.options.setCameraType(CameraType.FIRST_PERSON);
			onServer(level -> {
				serverPlayer().addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, -1, 3, false, false));
				serverPlayer().setHealth(20);
				wolf = (Wolf) spawn(EntityType.WOLF, 3.5, -7, 180, false);
				wolf.tame(serverPlayer());
				golem = (IronGolem) spawn(EntityType.IRON_GOLEM, -2.5, -5, 180, false);
				golem.setPlayerCreated(true);
				// If one happens to hit the other, they fight that out instead.
				wolf.setInvulnerable(true);
				golem.setInvulnerable(true);
			});
			stand(0.5, GROUND, -14.5, 0, 0);
		});
		when("the wolf and the golem to turn on the player", 200, () -> wolf.getTarget() == serverPlayer() && golem.getTarget() == serverPlayer(), () ->
			check(true, "the player's own wolf and golem turn on them"));
		after(8, () -> { });
		shoot("b5-pets-turn");
		when("them to hurt the player", 200, () -> serverPlayer().getHealth() < 20, () -> check(true, "and attack"));

		// 4. Peel the face off the thief with a real click, and put it back on.
		after(1, () -> {
			hold(new ItemStack(ModContent.PEELER));
			stand(blank.getX(), blank.getY(), blank.getZ() - 2.2, 0, 0);
		});
		after(6, () -> click(blank.getId()));
		after(5, () -> {
			ItemStack face = PlayerFaceItem.of(client.player);
			check(PlayerFaceItem.belongsTo(Game.find(client.player, stack -> stack.is(ModContent.PLAYER_FACE)), client.player) && !blank.hasFace(), "peeling the thief gives the face back");
			onServer(level -> blank.discard());
			hold(face);
		});
		shoot("b6-holding-your-face");
		after(1, () -> stand(0.5, GROUND, -14.5, 0, 0));
		when("the wolf to be angry again", 300, () -> wolf.getTarget() == serverPlayer(), this::lookUpAndClick);
		after(8, () -> {
			check(!isFaceless() && !Faceless.is(serverPlayer()), "right-clicking puts it on");
			check(wolf.getTarget() == null && golem.getTarget() == null, "and the wolf and golem stop at once");
			onServer(level -> serverPlayer().setHealth(20));
		});
		after(100, () -> {
			check(wolf.getTarget() == null && golem.getTarget() == null && serverPlayer().getHealth() == 20, "and leave the player alone for good");
			onServer(level -> {
				serverPlayer().getInventory().clearContent();
				golem.discard();
				wolf.setNoAi(true);
			});
			stand(wolf.getX(), wolf.getY(), wolf.getZ() - 2, 0, 0);
		});
		boolean[] sat = new boolean[1];
		after(6, () -> {
			sat[0] = wolf.isOrderedToSit();
			click(wolf.getId());
		});
		after(5, () -> {
			check(wolf.isOrderedToSit() != sat[0], "the wolf takes orders again");
			onServer(level -> wolf.discard());
		});

		// 5. A mask is taken first. Then kill a thief and pick the face up.
		after(1, () -> {
			wear(ModContent.looseFace(MobFace.CREEPER));
			stand(0.5, GROUND, -40.5, 0, 0);
			onServer(level -> blank = blank(0.5, -34, 180, false));
		});
		when("a Blank to take the mask", 300, () -> blank.hasFace(), () -> {
			check(!Faceless.is(serverPlayer()) && serverPlayer().getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "a Blank takes a worn creeper face and leaves the real one");
			onServer(level -> {
				blank.discard();
				blank = blank(0.5, -34, 180, false);
			});
		});
		when("a Blank to take the real face", 300, this::isFaceless, () -> onServer(level -> Game.hurt(blank, level.damageSources().playerAttack(serverPlayer()), 100)));
		after(15, () -> onServer(level -> {
			// The thief dies right beside the player, who may have picked the face up already.
			for (ItemEntity drop : level.getEntities(EntityType.ITEM, item -> item.getItem().is(ModContent.PLAYER_FACE))) {
				Game.teleport(serverPlayer(), level, drop.getX(), drop.getY(), drop.getZ(), 0, 0);
			}
		}));
		when("the face to be picked up", 100, () -> client.player.getMainHandItem().is(ModContent.PLAYER_FACE), this::lookUpAndClick);
		after(6, () -> check(!isFaceless(), "killing the thief and using what it drops works too"));

		// 6. The Nether and back without a face, then dying.
		after(1, () -> onServer(this::steal));
		after(5, () -> onServer(level -> {
			ServerLevel nether = level.getServer().getLevel(Level.NETHER);
			BlockPos.betweenClosed(-1, 99, 2, 1, 99, 4).forEach(pos -> nether.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
			BlockPos.betweenClosed(-1, 100, 2, 1, 102, 4).forEach(pos -> nether.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
			Game.teleport(serverPlayer(), nether, 0.5, 100, 3.5, 0, 0);
		}));
		when("Nether", 600, () -> client.level.dimension() == Level.NETHER, () -> { });
		after(20, () -> {
			check(isFaceless(), "a trip to the Nether doesn't give the face back");
			stand(0.5, GROUND, -40.5, 0, 0);
		});
		when("Overworld", 600, () -> client.level.dimension() == Level.OVERWORLD, () -> { });
		after(20, () -> {
			check(isFaceless(), "or the trip home");
			onServer(level -> Game.command(level, "kill @a"));
		});
		when("the death screen", 100, () -> client.screen instanceof DeathScreen, () -> client.player.respawn());
		when("respawning", 200, () -> client.player.isAlive() && !(client.screen instanceof DeathScreen), () -> { });
		after(10, () -> check(!isFaceless() && !Faceless.is(serverPlayer()), "but dying does"));

		// 7. Save, quit, come back.
		// Players can't be touched for three seconds after respawning.
		after(80, () -> onServer(this::steal));
		after(10, this::leaveWorld);
		after(20, this::reopenWorld);
		when("world again", 2400, this::inWorld, () -> { });
		after(60, () -> {
			check(isFaceless(), "the player is still faceless after reloading");
			onServer(level -> check(level.getEntities(ModContent.THE_BLANK, thief -> PlayerFaceItem.belongsTo(thief.face(), serverPlayer())).size() >= 1,
				"and a Blank still has the face"));
		});
		after(1, this::finish);
	}

	private boolean isFaceless() {
		return client.player != null && Faceless.is(client.player);
	}

	private TheBlank blank(double x, double z, float yaw, boolean statue) {
		return (TheBlank) spawn(ModContent.THE_BLANK, x, z, yaw, statue);
	}

	/** Skips the chase. */
	private void steal(ServerLevel level) {
		var player = serverPlayer();
		Game.makeTouchable(player);
		Mob thief = blank(player.getX(), player.getZ() + 1.5, 180, true);
		Game.attack(thief, player);
		check(Faceless.is(player), "face stolen again for the next check");
	}
}
