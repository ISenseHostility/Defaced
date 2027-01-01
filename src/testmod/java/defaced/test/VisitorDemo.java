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
import java.util.function.Predicate;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Plays in survival on a real server, which is run by tools/servertest.py. That server has the finished mod on it and nothing
 * else, so everything is either done by this player or asked of the server as a command.
 */
public class VisitorDemo extends Script {
	static final String NAME = "Visitor";
	/** High above the ground, where nothing grows. */
	static final int FLOOR = 120;
	private static final int Z = 4, WALL_Z = 7;
	private static final BlockPos TABLE = new BlockPos(2, FLOOR, Z), FURNACE = new BlockPos(5, FLOOR, Z), BARREL = new BlockPos(8, FLOOR, Z), ICE = new BlockPos(11, FLOOR, Z);
	static final BlockPos FURNACE_FACE = new BlockPos(16, FLOOR + 1, WALL_Z), BARREL_FACE = new BlockPos(18, FLOOR + 1, WALL_Z), ICE_FACE = new BlockPos(20, FLOOR + 1, WALL_Z);
	private static final String IRON = "minecraft:raw_iron", THIEF = "@e[type=defaced:the_blank,tag=thief,limit=1]", PEELED = "@e[tag=peeled,limit=1]";

	public VisitorDemo() {
		super("visitor");
	}

	// ---- what a player on somebody else's server can do ----

	private void walkTo(BlockPos block) {
		tell("tp " + NAME + " " + (block.getX() + 0.5) + " " + FLOOR + " " + (block.getZ() - 1.5) + " 0 20");
		when("getting there", 100, () -> client.player.blockPosition().distManhattan(block) < 4, () -> { });
		after(5, () -> { });
	}

	private void take(String name, Predicate<ItemStack> like) {
		when(name + " to be in the hotbar", 100, () -> slot(like) >= 0, () -> Game.select(client.player, Math.max(slot(like), 0)));
		after(3, () -> { });
	}

	private void take(Item item) {
		take(item.toString(), stack -> stack.is(item));
	}

	private void takePeeler() {
		take(ModContent.PEELER);
	}

	private int slot(Predicate<ItemStack> like) {
		for (int i = 0; i < 9; i++) {
			if (like.test(client.player.getInventory().getItem(i))) {
				return i;
			}
		}
		return -1;
	}

	private void press(int slot, int button, ClickType how) {
		client.gameMode.handleInventoryMouseClick(client.player.containerMenu.containerId, slot, button, how, client.player);
	}

	/** Moves the first thing like this from the player's own slots in an open screen to the other side. */
	private void putIn(Item item) {
		var slots = client.player.containerMenu.slots;
		for (int i = 0; i < slots.size(); i++) {
			if (slots.get(i).container == client.player.getInventory() && slots.get(i).getItem().is(item)) {
				press(i, 0, ClickType.QUICK_MOVE);
				return;
			}
		}
		check(false, "there is " + item + " to put in");
	}

	private FaceType on(BlockPos pos) {
		return ClientFaces.get(client.level, pos, Direction.NORTH);
	}

	private boolean isLit() {
		return ClientFaces.at(FURNACE_FACE).stream().anyMatch(FaceSync.Side::active);
	}

	private Creeper creeper(boolean peeled) {
		for (var entity : client.level.entitiesForRendering()) {
			if (entity instanceof Creeper creeper && (MobFaces.lost(creeper) != null) == peeled) {
				return creeper;
			}
		}
		return null;
	}

	private TheBlank thief() {
		for (var entity : client.level.entitiesForRendering()) {
			if (entity instanceof TheBlank blank && blank.hasFace()) {
				return blank;
			}
		}
		return null;
	}

	private static boolean isMine(LivingEntity me, ItemStack stack) {
		return stack.is(ModContent.PLAYER_FACE) && PlayerFaceItem.belongsTo(stack, (net.minecraft.world.entity.player.Player) me);
	}

	private void peelAndStick(BlockPos from, BlockPos to, FaceType type) {
		walkTo(from);
		takePeeler();
		after(1, () -> click(from, Direction.NORTH));
		when("the " + type + " to come off", 60, () -> client.level.getBlockState(from).is(ModContent.BLANK_BLOCK) && HeldFace.block(client.player.getMainHandItem()) == type, () ->
			check(HeldFace.block(client.player.getMainHandItem()) == type, "the " + type + " face comes off"));
		expect("execute if block " + at(from) + " defaced:blank_block", "Test passed", "and the server has a blank block there");
		walkTo(to);
		after(1, () -> click(to, Direction.NORTH));
		when("the " + type + " face to stick", 60, () -> on(to) == type, () -> check(on(to) == type, "it sticks to dirt"));
	}

	private static String at(BlockPos pos) {
		return pos.getX() + " " + pos.getY() + " " + pos.getZ();
	}

	private void loseFace() {
		tell("tp " + NAME + " 40.5 " + FLOOR + " 0.5 0 0");
		after(20, () -> { });
		tell("summon defaced:the_blank 40.5 " + FLOOR + " 6.5 {Tags:[\"thief\"]}");
		when("The Blank to take the player's face", 600, () -> Faceless.is(client.player), () -> { });
		tell("data merge entity " + THIEF + " {NoAI:1b}");
		after(5, () -> check(Faceless.is(client.player) && thief() != null && isMine(client.player, thief().face()), "The Blank takes the player's face and wears it"));
		expect("data get entity " + NAME + " \"defaced:faceless\"", "1b", "and the server knows");
	}

	@Override
	protected void script() {
		openTitleScreen();
		after(1, () -> connect(System.getProperty("defaced.server")));
		when("the server's world", 2400, this::inWorld, () -> check(client.getSingleplayerServer() == null, "joined a real server"));

		// 0. A quiet place in an ordinary world.
		tell(Game.rule("mob_spawning") + " false");
		tell(Game.rule("time") + " false");
		tell(Game.rule("mob_griefing") + " false");
		tell("time set 3000");
		// Servers kick anyone who hangs in the air for too long, unless they are in creative mode.
		tell("gamemode creative " + NAME);
		tell("tp " + NAME + " 20.5 140 0.5");
		until("fill 0 " + (FLOOR - 1) + " -16 47 " + (FLOOR - 1) + " 15 minecraft:stone", "Successfully filled|No blocks were filled");
		tell("fill 0 " + FLOOR + " -16 47 " + (FLOOR + 5) + " 15 minecraft:air");
		tell("fill 14 " + FLOOR + " " + WALL_Z + " 22 " + (FLOOR + 2) + " " + WALL_Z + " minecraft:dirt");
		tell("setblock " + at(TABLE) + " minecraft:crafting_table");
		tell("setblock " + at(FURNACE) + " minecraft:furnace[facing=north]");
		tell("setblock " + at(BARREL) + " minecraft:barrel[facing=north]");
		tell("setblock " + at(ICE) + " minecraft:ice");
		tell("tp " + NAME + " 20.5 " + FLOOR + " 0.5 0 0");
		tell("gamemode survival " + NAME);

		// 1. Make a Peeler.
		tell("give " + NAME + " minecraft:iron_ingot 2");
		tell("give " + NAME + " minecraft:stick 1");
		walkTo(TABLE);
		when("the ingredients", 100, () -> slot(stack -> stack.is(Items.STICK)) >= 0, () -> click(TABLE, Direction.NORTH));
		when("the crafting table", 60, () -> client.screen instanceof CraftingScreen, () -> {
			int hotbar = 37, iron = hotbar + slot(stack -> stack.is(Items.IRON_INGOT)), stick = hotbar + slot(stack -> stack.is(Items.STICK));
			press(iron, 0, ClickType.PICKUP);
			press(3, 1, ClickType.PICKUP);
			press(5, 0, ClickType.PICKUP);
			press(stick, 0, ClickType.PICKUP);
			press(7, 0, ClickType.PICKUP);
		});
		when("a Peeler to be made", 60, () -> client.player.containerMenu.getSlot(0).getItem().is(ModContent.PEELER), () -> press(0, 0, ClickType.QUICK_MOVE));
		after(5, () -> client.player.closeContainer());
		expect("clear " + NAME + " defaced:peeler 0", "1", "the player crafts a Peeler");

		// 2. Peel a furnace, stick it on dirt, and smelt something in it.
		peelAndStick(FURNACE, FURNACE_FACE, FaceType.FURNACE);
		tell("give " + NAME + " " + IRON + " 9");
		tell("give " + NAME + " minecraft:coal 2");
		take(Items.COAL);
		after(1, () -> click(FURNACE_FACE, Direction.NORTH));
		when("the furnace in the dirt", 60, () -> client.screen instanceof FurnaceScreen, () -> {
			putIn(Items.RAW_IRON);
			putIn(Items.COAL);
		});
		when("an ingot", 500, () -> client.player.containerMenu.slots.size() > 2 && client.player.containerMenu.getSlot(2).getItem().is(Items.IRON_INGOT), () -> press(2, 0, ClickType.QUICK_MOVE));
		after(10, () -> {
			check(isLit(), "the furnace in the dirt is burning");
			client.player.closeContainer();
		});
		expect("clear " + NAME + " minecraft:iron_ingot 0", "[1-9]", "and the player has an ingot out of it");
		expect("execute if block " + at(FURNACE_FACE) + " minecraft:dirt", "Test passed", "while the server still has dirt there");

		// 3. Two more, one of which has something in it before and after it is peeled.
		tell("give " + NAME + " minecraft:diamond 5");
		walkTo(BARREL);
		take(Items.DIAMOND);
		after(1, () -> click(BARREL, Direction.NORTH));
		when("the barrel", 60, () -> client.player.containerMenu != client.player.inventoryMenu, () -> putIn(Items.DIAMOND));
		after(10, () -> client.player.closeContainer());
		peelAndStick(BARREL, BARREL_FACE, FaceType.BARREL);
		tell("give " + NAME + " minecraft:emerald 7");
		take(Items.EMERALD);
		after(1, () -> click(BARREL_FACE, Direction.NORTH));
		when("the barrel in the dirt", 60, () -> client.player.containerMenu != client.player.inventoryMenu, () -> putIn(Items.EMERALD));
		after(10, () -> client.player.closeContainer());
		expect("clear " + NAME + " minecraft:emerald 0", "No items", "the emeralds are in the barrel face and not with the player");
		peelAndStick(ICE, ICE_FACE, FaceType.ICE);
		shoot("v1-wall");

		// 4. Take a creeper's face and stand next to another one with it on.
		tell("summon minecraft:creeper 30.5 " + FLOOR + " 5.5 {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f],Tags:[\"peeled\"]}");
		tell("tp " + NAME + " 30.5 " + FLOOR + " 3 0 0");
		takePeeler();
		when("the creeper", 60, () -> creeper(false) != null, () -> click(creeper(false).getId()));
		when("the creeper's face to come off", 60, () -> creeper(true) != null && HeldFace.mob(client.player.getMainHandItem()) != null, () -> check(HeldFace.mob(client.player.getMainHandItem()) == MobFace.CREEPER, "a creeper's face comes off"));
		expect("data get entity " + PEELED + " \"defaced:lost_face\"", "creeper", "and the server knows whose");
		tell("tp " + NAME + " 30.5 " + FLOOR + " -8 0 0");
		after(5, () -> client.options.keyShift.setDown(true));
		after(5, this::lookUpAndClick);
		after(5, () -> client.options.keyShift.setDown(false));
		take("the creeper's face", stack -> stack.is(ModContent.looseFace(MobFace.CREEPER).getItem()));
		after(1, this::lookUpAndClick);
		when("the mask to be on", 60, () -> client.player.getItemBySlot(EquipmentSlot.HEAD).is(ModContent.looseFace(MobFace.CREEPER).getItem()), () -> check(true, "the player puts it on"));
		expect("data get entity " + NAME, "defaced:creeper_face", "and the server sees them wear it");
		tell("summon minecraft:creeper 30.5 " + FLOOR + " -5.5 {PersistenceRequired:1b,Tags:[\"live\"]}");
		boolean[] hissed = new boolean[1];
		when("the other creeper", 60, () -> creeper(false) != null, () -> { });
		watch(100, () -> hissed[0] |= creeper(false) == null || creeper(false).getSwellDir() > 0);
		after(1, () -> check(!hissed[0], "a creeper three blocks away ignores them"));
		tell("item replace entity " + NAME + " armor.head with minecraft:air");
		tell("execute at @e[tag=live,limit=1] run tp " + NAME + " ~ ~ ~-2");
		when("it to hiss", 200, () -> creeper(false) != null && creeper(false).getSwellDir() > 0, () -> check(creeper(false) != null && creeper(false).getSwellDir() > 0, "and hisses once the face is off"));
		tell("kill @e[tag=live]");

		// 5. Lose their own face and win it back.
		after(20, () -> { });
		loseFace();
		tell("execute at " + THIEF + " run tp " + NAME + " ~ ~ ~-2 0 0");
		takePeeler();
		after(5, () -> click(thief().getId()));
		take("the player's own face", stack -> isMine(client.player, stack));
		after(1, () -> check(true, "the player peels their face off the thief"));
		after(1, this::lookUpAndClick);
		when("the face to be back on", 60, () -> !Faceless.is(client.player), () -> check(!Faceless.is(client.player), "and puts it back on"));
		expect("data get entity " + NAME + " \"defaced:faceless\"", "no elements", "and the server knows that too");
		tell("kill @e[type=defaced:the_blank]");

		// 6. Lose it again, and let someone else have a look.
		after(80, () -> { });
		loseFace();
		tell("tp " + NAME + " 18.5 " + FLOOR + " 3.5 0 0");
		if (Boolean.getBoolean("defaced.company")) {
			say("ready for company");
			when("the other player to have a look", 9000, () -> heard("seen it all"), () -> { });
			after(10, () -> {
				check(on(ICE_FACE) == null, "the player sees the other one take the ice off the wall");
				check(client.level.players().stream().anyMatch(player -> player != client.player && player.getItemBySlot(EquipmentSlot.HEAD).is(ModContent.looseFace(MobFace.ZOMBIE).getItem())), "and what they are wearing");
			});
			say("bye");
			when("the other player to leave", 600, () -> client.level.players().size() == 1, () -> { });
		} else {
			walkTo(ICE_FACE);
			takePeeler();
			after(1, () -> click(ICE_FACE, Direction.NORTH));
			when("the ice to come off the wall", 60, () -> on(ICE_FACE) == null, () -> { });
		}

		// 7. The server stops and starts again.
		ask("restart", answer -> { });
		when("the server to be gone", 200, () -> client.level == null, () -> check(ClientFaces.at(FURNACE_FACE).isEmpty(), "the player's game forgets the wall when the server stops"));
		after(5, () -> connect(System.getProperty("defaced.server")));
		when("the server's world again", 2400, this::inWorld, () -> { });
		when("the wall", 400, () -> on(FURNACE_FACE) != null, () -> { });
		after(20, () -> {
			check(on(FURNACE_FACE) == FaceType.FURNACE && on(BARREL_FACE) == FaceType.BARREL && on(ICE_FACE) == null, "the wall is as it was after the server starts again");
			check(client.level.getBlockState(FURNACE).is(ModContent.BLANK_BLOCK) && client.level.getBlockState(BARREL).is(ModContent.BLANK_BLOCK), "and so are the blank blocks");
			check(Faceless.is(client.player), "the player still has no face");
			check(thief() != null && isMine(client.player, thief().face()), "because the thief still has it");
			check(creeper(true) != null, "and the creeper still has none either");
		});
		expect("data get entity " + PEELED + " \"defaced:lost_face\"", "creeper", "the server agrees about the creeper");
		expect("data get entity " + NAME + " \"defaced:faceless\"", "1b", "about the player");
		expect("data get entity " + THIEF, "defaced:player_face", "and about the thief");
		walkTo(FURNACE_FACE);
		take("a hand that opens things", stack -> !stack.is(ModContent.PEELER));
		after(1, () -> click(FURNACE_FACE, Direction.NORTH));
		when("the furnace in the dirt", 60, () -> client.screen instanceof FurnaceScreen, () -> { });
		after(10, () -> {
			var menu = client.player.containerMenu;
			// One was taken out, and any other ingots are still in there.
			int left = menu.getSlot(0).getItem().getCount() + menu.getSlot(2).getItem().getCount();
			check(left >= 6 && left <= 8, "everything is still in the furnace face: " + left);
			client.player.closeContainer();
		});
		walkTo(BARREL_FACE);
		after(1, () -> click(BARREL_FACE, Direction.NORTH));
		when("the barrel in the dirt", 60, () -> client.player.containerMenu != client.player.inventoryMenu, () -> { });
		after(10, () -> {
			ItemStack inside = client.player.containerMenu.getSlot(0).getItem();
			check(inside.is(Items.EMERALD) && inside.getCount() == 7, "and in the barrel face: " + inside);
			client.player.closeContainer();
		});
		// Its own face turns the blank barrel back into one, with the diamonds that were in there all along.
		tell("item replace entity " + NAME + " weapon.mainhand with defaced:barrel_face");
		walkTo(BARREL);
		after(1, () -> click(BARREL, Direction.NORTH));
		expect("data get block " + at(BARREL) + " Items", "minecraft:diamond", "the blank barrel turns back into one, with what was in it");
		shoot("v2-after-restart");

		// 8. One turns up by itself at night.
		tell("kill @e[type=defaced:the_blank]");
		tell("gamemode creative " + NAME);
		tell("time set 18000");
		tell(Game.rule("mob_spawning") + " true");
		ask("wait for a blank", answer -> check(answer.startsWith("one came"), "The Blank turns up by itself at night: " + answer));
		after(1, this::finish);
	}
}
