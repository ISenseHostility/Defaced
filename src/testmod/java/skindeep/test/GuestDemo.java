package skindeep.test;

import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import skindeep.ClientFaces;
import skindeep.FaceSync;
import skindeep.FaceType;
import skindeep.HeldFace;
import skindeep.MobFace;
import skindeep.MobFaces;
import skindeep.ModContent;
import skindeep.blank.Faceless;
import skindeep.blank.PlayerFaceItem;
import skindeep.blank.TheBlank;

/** The other half of {@link HostDemo}. This game has no server of its own, so it only knows what it is told. */
public class GuestDemo extends Script {
	private static final String ADDRESS = "localhost:" + HostDemo.PORT;

	public GuestDemo() {
		super("guest");
	}

	private void join() {
		ConnectScreen.startConnecting(new TitleScreen(), client, ServerAddress.parseString(ADDRESS), new ServerData("Host", ADDRESS, /*? if >=1.21 {*/ServerData.Type.OTHER/*?} else {*//*false*//*?}*/), false/*? if >=1.21 {*/, null/*?}*/);
	}

	private FaceType on(BlockPos pos) {
		return ClientFaces.get(client.level, pos, Direction.NORTH);
	}

	private Player host() {
		return client.level.players().stream().filter(player -> player != client.player).findFirst().orElseThrow();
	}

	private <T> T find(Class<T> type) {
		for (var entity : client.level.entitiesForRendering()) {
			if (type.isInstance(entity)) {
				return type.cast(entity);
			}
		}
		throw new IllegalStateException("no " + type.getSimpleName() + " in sight");
	}

	@Override
	protected void script() {
		openTitleScreen();
		hear("open");
		after(20, this::join);
		when("the host's world", 1200, this::inWorld, () -> { });
		when("chunks", 400, () -> !client.level.getBlockState(HostDemo.FREE).isAir(), () -> { });
		after(60, () -> {
			for (FaceType type : FaceType.values()) {
				check(on(HostDemo.spot(type)) == type, "guest sees the " + type + " face that was there before");
			}
			check(ClientFaces.at(HostDemo.spot(FaceType.FURNACE)).stream().allMatch(FaceSync.Side::active), "and that the furnace is burning");
			int light = client.level.getBrightness(LightLayer.BLOCK, HostDemo.spot(FaceType.JACK_O_LANTERN).north());
			check(light == 14, "and the light of the lantern: " + light);
			check(MobFaces.lost(find(Creeper.class)) == MobFace.CREEPER, "and the creeper that had been peeled");
		});
		shoot("g1-arrival");
		say("joined");

		// 1. One sticks, the other peels.
		hear("stuck");
		after(5, () -> {
			check(on(HostDemo.FREE) == FaceType.SLIME, "guest sees the host's new face");
			click(HostDemo.FREE, Direction.NORTH);
		});
		after(10, () -> check(on(HostDemo.FREE) == null && HeldFace.block(client.player.getMainHandItem()) == FaceType.SLIME, "guest peels it off again"));
		say("peeled");

		// 2. Both click the same face at once.
		hear("race");
		say("racing");
		after(0, () -> click(HostDemo.RACE, Direction.NORTH));

		// 3. Both look into the same barrel.
		BlockPos barrel = HostDemo.spot(FaceType.BARREL);
		hear("barrel");
		after(1, () -> {
			check(HostDemo.lidOpen(barrel), "guest sees the lid open when the host looks in");
			click(barrel, Direction.NORTH);
		});
		// The hotbar comes after the barrel's 27 slots and 27 of the player's own.
		after(10, () -> client.gameMode.handleInventoryMouseClick(client.player.containerMenu.containerId, 54, 0, ClickType.QUICK_MOVE, client.player));
		after(5, () -> check(client.player.containerMenu.getSlot(0).getItem().is(Items.DIAMOND), "guest puts diamonds in"));
		say("diamonds in");
		hear("diamonds out");
		after(5, () -> check(client.player.containerMenu.getSlot(0).getItem().isEmpty(), "guest sees the host take them"));
		say("diamonds gone");
		hear("barrel peeled");
		after(5, () -> check(client.screen == null, "guest's screen closed with the barrel"));

		// 4. A mask only fools mobs about whoever is wearing it.
		hear("zombie");
		after(5, () -> click(find(Zombie.class).getId()));
		after(10, () -> check(MobFaces.lost(find(Zombie.class)) == MobFace.ZOMBIE, "guest peels a zombie"));
		say("zombie peeled");

		// 5. The Blank takes the guest's face, and the host wins it back.
		hear("stolen");
		after(5, () -> {
			check(Faceless.is(client.player) && !Faceless.is(host()), "guest knows their own face is gone and the host's is not");
			check(PlayerFaceItem.belongsTo(find(TheBlank.class).face(), client.player), "and who has it");
		});
		shoot("g2-faceless");
		hear("thrown");
		when("the face to be picked up", 200, () -> !Game.find(client.player, stack -> stack.is(ModContent.PLAYER_FACE)).isEmpty(), () -> {
			int slot = client.player.getInventory().findSlotMatchingItem(PlayerFaceItem.of(client.player));
			check(slot >= 0 && slot < 9, "guest picks up their own face");
			Game.select(client.player, Math.max(slot, 0));
		});
		after(5, this::lookUpAndClick);
		after(10, () -> check(!Faceless.is(client.player), "and puts it back on"));
		say("face back");

		// 6. Leave without a face and come back.
		hear("stolen again");
		after(5, () -> {
			check(Faceless.is(client.player), "guest is faceless again");
			Game.leaveWorld(client);
			check(ClientFaces.at(barrel).isEmpty() && ClientFaces.at(HostDemo.spot(FaceType.ICE)).isEmpty(), "guest forgets the wall on leaving");
		});
		say("left");
		hear("come back");
		after(20, this::join);
		when("the host's world again", 1200, this::inWorld, () -> { });
		when("chunks", 400, () -> !client.level.getBlockState(HostDemo.FREE).isAir(), () -> { });
		after(60, () -> {
			check(Faceless.is(client.player), "guest still has no face after coming back");
			checkWall("what changed meanwhile", FaceType.MAGMA);
		});
		say("back");

		// 7. Things change while the guest is far away.
		hear("far away");
		when("the wall to be out of sight", 400, () -> client.player.getX() > 300, () -> { });
		after(20, () -> { });
		say("is far away");
		hear("near again");
		when("chunks", 400, () -> client.player.getX() < 100 && !client.level.getBlockState(HostDemo.FREE).isAir(), () -> { });
		after(40, () -> {
			checkWall("what changed while they were far away", null);
			check(ClientFaces.get(client.level, HostDemo.FREE.above(), Direction.UP) == FaceType.JACK_O_LANTERN, "and the lantern on top");
		});
		// The game only takes in the light of a few chunks for every frame that it draws.
		when("the light to arrive", 400, () -> client.level.getBrightness(LightLayer.BLOCK, HostDemo.FREE.above(2)) == 14, () ->
			check(client.level.getBrightness(LightLayer.BLOCK, HostDemo.FREE.above(2)) == 14, "and its light"));
		say("is near again");

		// 8. Light a TNT face.
		hear("light it");
		after(1, () -> click(HostDemo.BOMB, Direction.NORTH));
		say("lit");
		hear("boom");
		after(5, () -> check(client.level.getBlockState(HostDemo.BOMB).isAir(), "guest sees the hole too"));
		say("seen the hole");

		// 9. The host closes the world.
		when("the world to close", 600, () -> client.level == null, () -> { });
		after(5, () -> check(ClientFaces.at(HostDemo.spot(FaceType.ICE)).isEmpty(), "guest forgets the wall when the host closes the world"));
		say("thrown out");
		after(1, this::finish);
	}

	private void checkWall(String what, FaceType free) {
		boolean right = on(HostDemo.FREE) == free;
		for (FaceType type : FaceType.values()) {
			boolean gone = type == FaceType.HONEY || type == FaceType.CRAFTING_TABLE || type == FaceType.BARREL;
			right &= on(HostDemo.spot(type)) == (gone ? null : type);
		}
		check(right, "guest sees " + what);
	}
}
