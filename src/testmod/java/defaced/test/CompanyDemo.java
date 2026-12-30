package defaced.test;

import defaced.ClientFaces;
import defaced.FaceSync;
import defaced.FaceType;
import defaced.HeldFace;
import defaced.MobFace;
import defaced.MobFaces;
import defaced.ModContent;
import defaced.blank.Faceless;
import defaced.blank.PlayerFaceItem;
import defaced.blank.TheBlank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;

/** A second player, who joins the server that {@link VisitorDemo} is on once there is something to see. */
public class CompanyDemo extends Script {
	private static final String NAME = "Company";

	public CompanyDemo() {
		super("company");
	}

	private FaceType on(BlockPos pos) {
		return ClientFaces.get(client.level, pos, Direction.NORTH);
	}

	private Player first() {
		return client.level.players().stream().filter(player -> player != client.player).findFirst().orElse(null);
	}

	private boolean thiefOf(Player owner) {
		for (var entity : client.level.entitiesForRendering()) {
			if (owner != null && entity instanceof TheBlank blank && PlayerFaceItem.belongsTo(blank.face(), owner)) {
				return true;
			}
		}
		return false;
	}

	private boolean peeledCreeper() {
		for (var entity : client.level.entitiesForRendering()) {
			if (entity instanceof Creeper mob && MobFaces.lost(mob) == MobFace.CREEPER) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected void script() {
		openTitleScreen();
		after(1, () -> connect(System.getProperty("defaced.server")));
		when("the server's world", 2400, this::inWorld, () -> { });
		tell("tp " + NAME + " 20.5 " + VisitorDemo.FLOOR + " 4.5 0 0");
		when("the wall", 600, () -> on(VisitorDemo.FURNACE_FACE) != null, () -> { });
		// Mobs and what is up with their faces arrive a little later than the chunks they are in.
		when("everyone to be in sight", 200, () -> thiefOf(first()) && peeledCreeper() && Faceless.is(first()), () -> { });
		after(20, () -> {
			check(on(VisitorDemo.FURNACE_FACE) == FaceType.FURNACE && on(VisitorDemo.BARREL_FACE) == FaceType.BARREL && on(VisitorDemo.ICE_FACE) == FaceType.ICE, "someone who joins later sees every face on the wall");
			check(ClientFaces.at(VisitorDemo.FURNACE_FACE).stream().anyMatch(FaceSync.Side::active), "and that the furnace is burning");
			Player first = first();
			check(Faceless.is(first) && !Faceless.is(client.player), "that the other player has no face");
			check(thiefOf(first), "who has it");
			check(peeledCreeper(), "and a creeper without one");
		});
		shoot("c1-company");
		tell("item replace entity " + NAME + " armor.head with defaced:zombie_face");
		tell("item replace entity " + NAME + " weapon.mainhand with defaced:peeler");
		when("the Peeler", 60, () -> client.player.getMainHandItem().is(ModContent.PEELER), () -> click(VisitorDemo.ICE_FACE, Direction.NORTH));
		when("the ice to come off", 60, () -> on(VisitorDemo.ICE_FACE) == null && HeldFace.block(client.player.getMainHandItem()) == FaceType.ICE, () ->
			check(HeldFace.block(client.player.getMainHandItem()) == FaceType.ICE, "they can take one with them"));
		say("seen it all");
		when("the other player to say goodbye", 1200, () -> heard("bye"), () -> { });
		after(5, this::finish);
	}
}
