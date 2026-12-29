package defaced.test;

import defaced.ClientFaces;
import defaced.FaceSync;
import defaced.FaceType;
import defaced.Faces;
import defaced.HeldFace;
import defaced.MobFace;
import defaced.MobFaces;
import defaced.ModContent;
import defaced.blank.Faceless;
import defaced.blank.PlayerFaceItem;
import defaced.blank.TheBlank;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** One half of a game for two: opens a world to the network and plays in it with {@link GuestDemo}, which runs in another game. */
public class HostDemo extends Script {
	static final int PORT = 25599;
	static final int WALL_Z = 9;
	/** Bare spots on the wall, for things that happen while both are watching. */
	static final BlockPos FREE = new BlockPos(-3, GROUND + 3, WALL_Z), RACE = new BlockPos(3, GROUND + 3, WALL_Z), BOMB = new BlockPos(30, GROUND + 1, WALL_Z);

	private TheBlank thief;
	private Mob mob;
	private IronGolem golem;
	private Wolf wolf;

	public HostDemo() {
		super("host");
	}

	static BlockPos spot(FaceType type) {
		return new BlockPos(type.ordinal() * 2 - 10, GROUND + 1, WALL_Z);
	}

	private ServerPlayer guest() {
		return client.getSingleplayerServer().getPlayerList().getPlayers().stream().filter(player -> player != serverPlayer()).findFirst().orElseThrow();
	}

	/** The guest, as the host's game sees them. */
	private Player guestSeen() {
		return client.level.players().stream().filter(player -> player != client.player).findFirst().orElseThrow();
	}

	private void place(ServerPlayer player, double x, double z, float yaw) {
		onServer(level -> Game.teleport(player, level, x, GROUND, z, yaw, 0));
	}

	private void give(ServerPlayer player, ItemStack stack) {
		onServer(level -> player.setItemInHand(InteractionHand.MAIN_HAND, stack));
	}

	/** How many of something there are, lying around or with either player. */
	private int count(ServerLevel level, Item item) {
		int count = guest().getInventory().countItem(item) + serverPlayer().getInventory().countItem(item);
		for (ItemEntity lying : level.getEntities(EntityType.ITEM, any -> any.getItem().is(item))) {
			count += lying.getItem().getCount();
		}
		return count;
	}

	private void clear(ServerLevel level) {
		level.getEntities(EntityType.ITEM, any -> true).forEach(ItemEntity::discard);
		List.of(guest(), serverPlayer()).forEach(player -> player.getInventory().clearContent());
	}

	private TheBlank blank(double x, double z, boolean statue) {
		return (TheBlank) spawn(ModContent.THE_BLANK, x, z, 180, statue);
	}

	@Override
	protected void script() {
		forgetSignals();
		openFlatWorld();
		// Everything here is done before the guest arrives, so they have to be told about it when they do.
		after(80, () -> {
			onServer(level -> {
				fill(level, -12, GROUND, WALL_Z, 12, GROUND + 4, WALL_Z, Blocks.STONE_BRICKS);
				for (FaceType type : FaceType.values()) {
					Faces.stick(level, spot(type), Direction.NORTH, type);
				}
				Container furnace = (Container) Faces.getStuck(level, spot(FaceType.FURNACE), Direction.NORTH).container();
				furnace.setItem(0, new ItemStack(Items.RAW_IRON, 64));
				furnace.setItem(1, new ItemStack(Items.COAL_BLOCK));
				MobFaces.peel(spawn(EntityType.CREEPER, 5.5, 5.5, 180, true));
			});
			stand(-6.5, GROUND, 4.5, 0, 0);
			var server = client.getSingleplayerServer();
			// Neither game is signed in to an account.
			server.setUsesAuthentication(false);
			check(server.publishServer(GameType.SURVIVAL, false, PORT), "the world is open to the network");
		});
		say("open");
		hear("joined");

		// 1. One sticks, the other peels.
		after(1, () -> {
			onServer(level -> serverPlayer().setGameMode(GameType.SURVIVAL));
			place(serverPlayer(), -2.5, 6, 0);
			place(guest(), -3.5, 6, 0);
			hold(ModContent.looseFace(FaceType.SLIME));
			give(guest(), new ItemStack(ModContent.PEELER));
		});
		after(10, () -> click(FREE, Direction.NORTH));
		after(5, () -> check(ClientFaces.get(client.level, FREE, Direction.NORTH) == FaceType.SLIME, "host sticks a face on the wall"));
		say("stuck");
		hear("peeled");
		after(10, () -> {
			check(ClientFaces.get(client.level, FREE, Direction.NORTH) == null, "host sees it go when the guest peels it");
			onServer(level -> check(HeldFace.block(guest().getMainHandItem()) == FaceType.SLIME, "and it is on the guest's Peeler"));
		});

		// 2. Both click the same face at once.
		after(1, () -> {
			onServer(level -> {
				clear(level);
				Faces.stick(level, RACE, Direction.NORTH, FaceType.ICE);
			});
			place(serverPlayer(), 2.5, 6, 0);
			place(guest(), 4.5, 6, 0);
			hold(new ItemStack(ModContent.PEELER));
			give(guest(), new ItemStack(ModContent.PEELER));
		});
		after(10, () -> { });
		say("race");
		hear("racing");
		after(0, () -> click(RACE, Direction.NORTH));
		after(20, () -> onServer(level -> {
			boolean host = HeldFace.block(serverPlayer().getMainHandItem()) != null, guest = HeldFace.block(guest().getMainHandItem()) != null;
			check(host != guest && Faces.get(level, RACE, Direction.NORTH) == null, "when both peel the same face, exactly one gets it: the " + (host ? "host" : "guest"));
			clear(level);
			guest().getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
		}));

		// 3. Both look into the same barrel.
		BlockPos barrel = spot(FaceType.BARREL);
		after(1, () -> {
			place(serverPlayer(), barrel.getX() - 0.5, 6, 0);
			place(guest(), barrel.getX() + 1.5, 6, 0);
		});
		after(10, () -> click(barrel, Direction.NORTH));
		after(5, () -> { });
		say("barrel");
		hear("diamonds in");
		after(5, () -> {
			check(client.player.containerMenu.getSlot(0).getItem().is(Items.DIAMOND), "host sees the guest's diamonds arrive in the barrel");
			client.gameMode.handleInventoryMouseClick(client.player.containerMenu.containerId, 0, 0, ClickType.QUICK_MOVE, client.player);
		});
		after(5, () -> check(client.player.getInventory().countItem(Items.DIAMOND) == 5, "and takes them"));
		say("diamonds out");
		hear("diamonds gone");
		after(1, () -> client.player.closeContainer());
		after(5, () -> {
			check(lidOpen(barrel), "the lid stays open while the guest is still looking");
			stand(barrel.getX() + 0.5, GROUND, 5, 0, 5);
		});
		shoot("h1-lid");
		after(1, () -> onServer(level -> ((Container) Faces.getStuck(level, barrel, Direction.NORTH).container()).setItem(3, new ItemStack(Items.EMERALD, 7))));
		after(5, () -> hold(new ItemStack(ModContent.PEELER)));
		after(5, () -> click(barrel, Direction.NORTH));
		after(10, () -> onServer(level -> {
			check(guest().containerMenu == guest().inventoryMenu, "peeling the barrel closes it for the guest");
			check(count(level, Items.EMERALD) == 7 && count(level, Items.DIAMOND) == 5, "and what was in it drops exactly once: " + count(level, Items.EMERALD) + " emeralds, " + count(level, Items.DIAMOND) + " diamonds");
		}));
		say("barrel peeled");

		// 4. A mask only fools mobs about whoever is wearing it.
		after(1, () -> onServer(level -> {
			clear(level);
			mob = spawn(EntityType.ZOMBIE, -20.5, 4.5, 0, false);
			mob.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
			mob.setNoAi(true);
			guest().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModContent.PEELER));
			for (ServerPlayer player : List.of(serverPlayer(), guest())) {
				player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, -1, 3, false, false));
				player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, -1, 0, false, false));
			}
			Game.setTime(level, 18000);
		}));
		after(1, () -> {
			place(serverPlayer(), -20.5, -3, 0);
			place(guest(), -20.5, 2.3, 0);
		});
		after(10, () -> { });
		say("zombie");
		hear("zombie peeled");
		after(10, () -> {
			check(MobFaces.lost((Mob) client.level.getEntity(mob.getId())) == MobFace.ZOMBIE, "host sees the zombie that the guest peeled");
			onServer(level -> {
				check(HeldFace.mob(guest().getMainHandItem()) == MobFace.ZOMBIE, "and the guest has its face");
				mob.discard();
				guest().getInventory().clearContent();
				guest().setItemSlot(EquipmentSlot.HEAD, ModContent.looseFace(MobFace.ZOMBIE));
				// Much closer to the guest than to the host.
				mob = spawn(EntityType.ZOMBIE, -20.5, 5.5, 180, false);
			});
		});
		when("the zombie to pick someone", 300, () -> mob.getTarget() != null, () -> { });
		after(20, () -> {
			check(mob.getTarget() == serverPlayer(), "a zombie walks past the guest in a zombie mask and goes for the host");
			check(guestSeen().getItemBySlot(EquipmentSlot.HEAD).is(ModContent.looseFace(MobFace.ZOMBIE).getItem()), "host sees the guest's mask");
			onServer(level -> {
				mob.discard();
				clear(level);
				Game.setTime(level, 3000);
			});
		});

		// 5. The Blank takes the guest's face, and the host wins it back.
		after(1, () -> {
			place(serverPlayer(), -40.5, -8, 0);
			place(guest(), -40.5, 0, 0);
		});
		after(20, () -> onServer(level -> thief = blank(-40.5, 7, false)));
		when("the Blank to take a face", 400, () -> thief.hasFace(), () -> { });
		after(5, () -> {
			onServer(level -> {
				check(Faceless.is(guest()) && !Faceless.is(serverPlayer()), "the Blank takes the face of the guest, who is closer, and not the host's");
				check(PlayerFaceItem.belongsTo(thief.face(), guest()), "and wears it");
				thief.setNoAi(true);
				thief.teleportTo(-39, GROUND, 0);
				thief.setYRot(180);
				thief.setYBodyRot(180);
				thief.setYHeadRot(180);
				Game.teleport(guest(), level, -42, GROUND, 0, 180, 0);
				guest().setYHeadRot(180);
			});
			place(serverPlayer(), -40.5, -3.5, 0);
			check(Faceless.is(guestSeen()), "host sees that the guest has no face");
			check(!Faceless.is(client.player), "and still has their own");
		});
		say("stolen");
		shoot("h2-guest-and-thief");
		after(1, () -> onServer(level -> {
			golem = (IronGolem) spawn(EntityType.IRON_GOLEM, -40.5, 6, 180, false);
			wolf = (Wolf) spawn(EntityType.WOLF, -38.5, 6, 180, false);
			wolf.tame(serverPlayer());
		}));
		// It may start with the thief, who is a monster after all.
		Set<LivingEntity> targets = new LinkedHashSet<>();
		when("the golem to go for the guest", 300, () -> {
			if (golem.getTarget() != null) {
				targets.add(golem.getTarget());
			}
			return golem.getTarget() == guest();
		}, () -> { });
		after(20, () -> onServer(level -> {
			check(golem.getTarget() == guest() && !targets.contains(serverPlayer()),
				"an iron golem goes for the guest and not the host: " + targets.stream().map(target -> target.getName().getString()).toList());
			check(wolf.getTarget() == null, "the host's wolf leaves both alone");
			golem.setNoAi(true);
			thief.teleportTo(-39, GROUND, 0);
			clear(level);
		}));
		after(1, () -> {
			hold(new ItemStack(ModContent.PEELER));
			place(serverPlayer(), -39, -2.2, 0);
		});
		after(10, () -> click(thief.getId()));
		Predicate<ItemStack> face = stack -> stack.is(ModContent.PLAYER_FACE);
		after(10, () -> {
			ItemStack won = Game.find(client.player, face);
			check(PlayerFaceItem.belongsTo(won, guestSeen()), "host peels the guest's face off the thief: " + won.getHoverName().getString());
			onServer(level -> thief.discard());
			hold(won);
		});
		shoot("h3-holding-their-face");
		after(1, this::lookUpAndClick);
		after(5, () -> check(client.player.getMainHandItem().is(ModContent.PLAYER_FACE) && !Faceless.is(client.player), "host can't wear someone else's face"));
		after(1, () -> onServer(level -> {
			golem.setNoAi(false);
			golem.setTarget(null);
		}));
		when("the golem to pick someone again", 300, () -> golem.getTarget() == guest(), () -> { });
		// The server only hears where the host is looking on the next tick.
		after(1, () -> client.player.setXRot(0));
		after(5, () -> check(client.player.drop(true), "host throws it to the guest"));
		after(50, () -> onServer(level -> level.getEntities(EntityType.ITEM, item -> face.test(item.getItem())).forEach(item ->
			Game.teleport(guest(), level, item.getX(), item.getY(), item.getZ(), 0, 0))));
		say("thrown");
		hear("face back");
		after(10, () -> {
			check(!Faceless.is(guestSeen()), "host sees the guest's face again");
			onServer(level -> {
				check(!Faceless.is(guest()) && golem.getTarget() == null, "and the golem has calmed down");
				golem.discard();
				wolf.discard();
			});
		});

		// 6. A guest without a face leaves and comes back.
		after(1, () -> onServer(level -> {
			clear(level);
			guest().invulnerableTime = 0;
			thief = blank(guest().getX(), guest().getZ() + 1.5, true);
			Game.attack(thief, guest());
			check(Faceless.is(guest()), "the guest's face is stolen again");
		}));
		say("stolen again");
		hear("left");
		when("the guest to be gone", 200, () -> client.level.players().size() == 1, () -> { });
		// While they are away, a face goes and another comes.
		after(5, () -> onServer(level -> {
			Faces.peel(level, spot(FaceType.HONEY), Direction.NORTH);
			Faces.stick(level, FREE, Direction.NORTH, FaceType.MAGMA);
			level.setBlockAndUpdate(spot(FaceType.CRAFTING_TABLE), Blocks.AIR.defaultBlockState());
		}));
		say("come back");
		hear("back");
		after(10, () -> {
			check(Faceless.is(guestSeen()), "host sees that the returning guest still has no face");
			onServer(level -> Game.teleport(guest(), level, 400, GROUND, 400, 0, 0));
		});

		// 7. Things change while the guest is far away.
		say("far away");
		hear("is far away");
		after(1, () -> onServer(level -> {
			Faces.peel(level, FREE, Direction.NORTH);
			Faces.stick(level, FREE.above(), Direction.UP, FaceType.JACK_O_LANTERN);
			Game.teleport(guest(), level, -3.5, GROUND, 4, 0, 0);
			fill(level, BOMB.getX() - 3, GROUND, WALL_Z, BOMB.getX() + 3, GROUND + 3, WALL_Z, Blocks.STONE_BRICKS);
			Faces.stick(level, BOMB, Direction.NORTH, FaceType.TNT);
		}));
		say("near again");
		hear("is near again");

		// 8. The guest lights a TNT face.
		after(1, () -> {
			place(serverPlayer(), 30.5, -8, 0);
			place(guest(), 30.5, 6, 0);
			give(guest(), new ItemStack(Items.FLINT_AND_STEEL));
		});
		after(10, () -> { });
		say("light it");
		hear("lit");
		after(5, () -> {
			boolean burning = false;
			for (var entity : client.level.entitiesForRendering()) {
				burning |= entity instanceof PrimedTnt;
			}
			check(burning && ClientFaces.get(client.level, BOMB, Direction.NORTH) == null, "host sees the TNT the guest lit");
			place(guest(), 28.5, -8, 0);
		});
		after(100, () -> check(client.level.getBlockState(BOMB).isAir(), "and the hole it leaves"));
		say("boom");
		hear("seen the hole");

		// 9. The host closes the world with the guest still in it.
		after(1, this::leaveWorld);
		hear("thrown out");
		after(20, this::reopenWorld);
		when("world again", 2400, this::inWorld, () -> { });
		after(60, () -> {
			check(ClientFaces.get(client.level, FREE.above(), Direction.UP) == FaceType.JACK_O_LANTERN, "the wall is as it was after reopening the world");
			finish();
		});
	}

	static boolean lidOpen(BlockPos barrel) {
		return ClientFaces.at(barrel).stream().anyMatch(FaceSync.Side::active);
	}
}
