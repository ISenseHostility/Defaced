package defaced.test;

import defaced.HeldFace;
import defaced.MobFace;
import defaced.MobFaces;
import defaced.ModContent;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Peels every mob, wears their faces, and stands next to creepers. */
public class MobDemo extends Script {
	private static final List<MobFace> FIRST = List.of(MobFace.CREEPER, MobFace.ZOMBIE, MobFace.SKELETON, MobFace.SPIDER, MobFace.ENDERMAN);
	private static final int MOB_Z = 8;

	private final int[] ids = new int[MobFace.values().length];
	/** Kept rather than looked up, so that one that has exploded fails the checks instead of stopping the demo. */
	private Creeper creeper;

	public MobDemo() {
		super("mobs");
	}

	@Override
	protected void script() {
		openFlatWorld();
		after(1, () -> onServer(level -> {
			// Keeps the sun off, or the zombies and skeletons would burn.
			fill(level, -8, GROUND + 6, 3, 40, GROUND + 6, 14, Blocks.SEA_LANTERN);
			for (MobFace face : MobFace.values()) {
				Mob mob = spawn(face.mob(), x(face), MOB_Z, 180, true);
				ids[face.ordinal()] = mob.getId();
			}
			Zombie baby = (Zombie) spawn(EntityType.ZOMBIE, 34.5, MOB_Z, 180, true);
			baby.setBaby(true);
			MobFaces.peel(baby);
			for (int i = 0; i < 3; i++) {
				MobFaces.peel(spawn(List.of(EntityType.CREEPER, EntityType.SPIDER, EntityType.ENDERMAN).get(i), 36 + i * 1.8, MOB_Z, 180, true));
			}
		}));

		// 1. Peel all of them by right-clicking them.
		after(5, () -> stand(0.5, GROUND, 3.6, 0, 4));
		shoot("m1-mobs-before");
		for (MobFace face : MobFace.values()) {
			after(2, () -> {
				stand(x(face), GROUND, MOB_Z - 2.6, 0, 0);
				hold(new ItemStack(ModContent.PEELER));
			});
			after(5, () -> click(ids[face.ordinal()]));
			// The answer comes back from the server, which can take a moment on a busy computer.
			when("the " + face + " to be peeled", 60, () -> lostOnClient(ids[face.ordinal()]) == face && HeldFace.mob(client.player.getMainHandItem()) != null, () -> {
				check(lostOnClient(ids[face.ordinal()]) == face, "the " + face + " has a blank face on screen");
				check(HeldFace.mob(client.player.getMainHandItem()) == face, "and its face is on the Peeler");
			});
		}
		after(2, () -> {
			stand(0.5, GROUND, 3.6, 0, 4);
			ItemStack peeler = new ItemStack(ModContent.PEELER);
			HeldFace.set(peeler, MobFace.CREEPER);
			hold(peeler);
		});
		shoot("m2-mobs-after");
		// A step back for each of them that doesn't fit in the picture.
		int more = Math.max(MobFace.values().length - 10, 0);
		after(1, () -> stand(16.5 - more * 0.95, GROUND, 3.6 - more * 0.7, 0, 4));
		shoot("m3-other-mobs-after");
		after(1, () -> stand(33, GROUND, 5, -50, 8));
		shoot("m4-blank-faces-from-the-side");

		// 2. What wearing one looks like.
		for (MobFace face : List.of(MobFace.CREEPER, MobFace.SPIDER, MobFace.ENDERMAN)) {
			after(1, () -> {
				hold(ItemStack.EMPTY);
				wear(ModContent.looseFace(face));
				stand(-20.5, GROUND, 0.5, 200, 0);
				client.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			});
			shoot("m5-wearing-" + face.getSerializedName());
		}
		after(1, () -> {
			client.options.setCameraType(CameraType.FIRST_PERSON);
			onServer(level -> {
				var inventory = serverPlayer().getInventory();
				inventory.clearContent();
				for (MobFace face : MobFace.values()) {
					ItemStack loaded = new ItemStack(ModContent.PEELER);
					HeldFace.set(loaded, face);
					inventory.setItem(9 + face.ordinal(), ModContent.looseFace(face));
					inventory.setItem(22 + face.ordinal(), loaded);
				}
				inventory.setItem(0, ModContent.looseFace(MobFace.CREEPER));
				serverPlayer().setItemSlot(EquipmentSlot.HEAD, ModContent.looseFace(MobFace.SKELETON));
				serverPlayer().setGameMode(GameType.SURVIVAL);
			});
		});
		after(10, () -> {
			List<String> wrong = new java.util.ArrayList<>();
			for (MobFace face : MobFace.values()) {
				String shown = Game.picture(client, client.player.getInventory().getItem(22 + face.ordinal()));
				if (!shown.equals("defaced:face/" + face.getSerializedName())) {
					wrong.add(face + " looks like " + shown);
				}
			}
			check(wrong.isEmpty(), "a Peeler shows the mob's face that is on it: " + wrong);
			client.setScreen(new InventoryScreen(client.player));
		});
		shoot("m6-items");
		after(1, () -> client.setScreen(null));
		shoot("m7-holding-a-face");

		// 3. Survival, next to a live creeper.
		after(1, () -> {
			onServer(level -> {
				serverPlayer().getInventory().clearContent();
				fill(level, 58, GROUND, -4, 66, GROUND + 2, 8, Blocks.GLASS);
				fill(level, 59, GROUND, -3, 65, GROUND + 2, 7, Blocks.AIR);
			});
			wear(ModContent.looseFace(MobFace.CREEPER));
			stand(62.5, GROUND, 3, 0, 0);
		});
		after(10, () -> onServer(level -> {
			creeper = (Creeper) spawn(EntityType.CREEPER, 62.5, 5, 180, false);
			// It hisses for longer than usual, or a slow computer wouldn't get anything done before it explodes.
			Game.command(level, "data merge entity " + creeper.getStringUUID() + " {Fuse:300s}");
		}));
		boolean[] hissed = new boolean[1];
		watch(80, () -> hissed[0] |= creeper.getSwellDir() > 0);
		after(1, () -> {
			check(!hissed[0] && creeper.isAlive(), "a creeper two blocks away ignores a player in a creeper face for four seconds");
			wear(ItemStack.EMPTY);
			hold(ModContent.looseFace(MobFace.CREEPER));
		});
		when("the creeper to hiss once the face is off", 100, () -> creeper.getSwellDir() > 0, () ->
			lookUpAndClick());
		after(60, () -> {
			check(serverPlayer().getItemBySlot(EquipmentSlot.HEAD).getItem() == ModContent.looseFace(MobFace.CREEPER).getItem(), "right-clicking puts the face on");
			check(creeper.isAlive() && creeper.getSwellDir() < 0, "which puts out a creeper that was already hissing");
			wear(ItemStack.EMPTY);
			hold(new ItemStack(ModContent.PEELER));
		});
		when("the creeper to hiss again", 100, () -> creeper.getSwellDir() > 0, () -> click(creeper.getId()));
		// It walks about, so a click can miss. Another one after it worked would give the face back.
		int[] patience = new int[1];
		when("right-clicking a hissing creeper to peel it", 200, () -> {
			if (++patience[0] % 20 == 0 && HeldFace.mob(serverPlayer().getMainHandItem()) == null) {
				click(creeper.getId());
			}
			return lostOnClient(creeper.getId()) == MobFace.CREEPER;
		}, () -> check(creeper.isAlive(), "in time"));
		after(3, () -> hissed[0] = false);
		watch(80, () -> hissed[0] |= creeper.getSwellDir() > 0);
		// Hold it still for the picture. It may have wandered up to the glass, and then the player would end up behind that.
		after(1, () -> onServer(level -> {
			creeper.setNoAi(true);
			Game.move(creeper, 62.5, GROUND, 4.5, 180, 0);
		}));
		after(5, () -> {
			stand(creeper.getX(), creeper.getY(), creeper.getZ() - 2.2, 0, 5);
			onServer(level -> Game.move(creeper, creeper.getX(), creeper.getY(), creeper.getZ(), 180, 0));
			onServer(level -> creeper.setYHeadRot(180));
		});
		shoot("m8-peeled-creeper");
		after(1, () -> onServer(level -> creeper.setNoAi(false)));
		after(1, () -> {
			check(!hissed[0] && creeper.isAlive(), "and it ignores the bare-faced player from then on");
			check(serverPlayer().getHealth() == serverPlayer().getMaxHealth(), "nobody got hurt");
			click(creeper.getId());
		});
		when("the creeper to hiss after getting its face back", 100, () -> creeper.getSwellDir() > 0, () -> {
			check(MobFaces.lost(creeper) == null, "giving the face back makes it dangerous again");
			onServer(level -> {
				creeper.discard();
				serverPlayer().setGameMode(GameType.CREATIVE);
			});
		});

		// 4. Save, quit, come back.
		after(1, () -> stand(0.5, GROUND, 3.6, 0, 4));
		after(20, this::leaveWorld);
		after(20, this::reopenWorld);
		when("world again", 2400, this::inWorld, () -> { });
		after(60, () -> {
			for (MobFace face : MobFace.values()) {
				boolean blank = client.level.getEntities(null, client.player.getBoundingBox().inflate(40)).stream()
					.anyMatch(e -> e.getType() == face.mob() && e instanceof Mob mob && MobFaces.lost(mob) == face);
				check(blank, "the " + face + " is still faceless after reloading");
			}
		});
		shoot("m9-reloaded");

		// 5. What is up with a mob's face must not get here before the mob does, even if both come while the game is busy.
		Mob[] late = new Mob[1];
		after(1, () -> {
			onServer(level -> {
				late[0] = spawn(EntityType.CREEPER, 2.5, 6, 180, true);
				MobFaces.peel(late[0]);
			});
			long until = System.currentTimeMillis() + 1500;
			client.managedBlock(() -> System.currentTimeMillis() > until);
		});
		when("a new creeper", 200, () -> client.level.getEntity(late[0].getId()) != null, () -> { });
		after(20, () -> check(lostOnClient(late[0].getId()) == MobFace.CREEPER, "a faceless mob that just turned up has no face here either"));
		after(1, this::finish);
	}

	private MobFace lostOnClient(int id) {
		return client.level.getEntity(id) instanceof Mob mob ? MobFaces.lost(mob) : null;
	}

	/** The five best-known mobs stand together, the rest sixteen blocks along. */
	private static double x(MobFace face) {
		int i = FIRST.indexOf(face);
		if (i >= 0) {
			return 0.5 + (2 - i) * 1.9;
		}
		int others = 0;
		for (MobFace other : MobFace.values()) {
			if (other == face) {
				break;
			}
			others += FIRST.contains(other) ? 0 : 1;
		}
		return 16.5 + (2 - others) * 1.9;
	}
}
