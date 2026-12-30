package defaced.test;

import defaced.BlankBlockEntity;
import defaced.ChunkFaces;
import defaced.ClientFaces;
import defaced.FaceOwner;
import defaced.FaceType;
import defaced.Faces;
import defaced.HeldFace;
import defaced.MobFace;
import defaced.MobFaces;
import defaced.ModContent;
import defaced.blank.Faceless;
import defaced.blank.PlayerFaceItem;
import defaced.blank.TheBlank;
import java.nio.file.Files;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;

/**
 * Fills a world with one of everything the mod can save. If that world is there already, it checks that all of it still is,
 * so to test an upgrade, run this again in a newer version with the world from the older one.
 */
public class UpgradeDemo extends Script {
	private static final String OWN = "defaced-upgrade";
	/** Can also be any other world, for a list of what is in it. */
	private static final String WORLD = System.getProperty("defaced.world", OWN);
	private static final int WALL_Z = 9;
	private static final BlockPos BLANK_FURNACE = new BlockPos(-6, GROUND, 6), BLANK_BARREL = new BlockPos(-4, GROUND, 6);
	private static final int IRON = 64, GOLD = 9, EMERALDS = 17, DAMAGE = 7;

	public UpgradeDemo() {
		super("upgrade");
	}

	private static BlockPos spot(FaceType type) {
		return new BlockPos(type.ordinal() * 2 - 10, GROUND + 1, WALL_Z);
	}

	private static ItemStack sword() {
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		sword.setDamageValue(DAMAGE);
		//? if >=1.21 {
		sword.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Peelgrim"));
		//?} else {
		/*sword.setHoverName(Component.literal("Peelgrim"));
		*///?}
		return sword;
	}

	private static boolean isSword(ItemStack stack) {
		return stack.is(Items.DIAMOND_SWORD) && stack.getDamageValue() == DAMAGE && stack.getHoverName().getString().equals("Peelgrim");
	}

	private static boolean holds(ItemStack stack, Item item, int count) {
		return stack.is(item) && stack.getCount() == count;
	}

	private static Container inside(ServerLevel level, FaceType type) {
		return (Container) Faces.getStuck(level, spot(type), Direction.NORTH).container();
	}

	private static Container peeledBlock(ServerLevel level, BlockPos pos, Block block) {
		level.setBlockAndUpdate(pos, block.defaultBlockState());
		return (Container) level.getBlockEntity(pos);
	}

	@Override
	protected void script() {
		if (!WORLD.equals(OWN)) {
			list();
		} else if (Files.isDirectory(client.gameDirectory.toPath().resolve("saves").resolve(WORLD))) {
			check();
		} else {
			build();
		}
	}

	private void build() {
		openFlatWorld();
		after(80, () -> onServer(level -> {
			fill(level, -12, GROUND, WALL_Z, 12, GROUND + 3, WALL_Z, Blocks.STONE_BRICKS);
			for (FaceType type : FaceType.values()) {
				Faces.stick(level, spot(type), Direction.NORTH, type);
			}
			inside(level, FaceType.FURNACE).setItem(0, new ItemStack(Items.RAW_IRON, IRON));
			inside(level, FaceType.FURNACE).setItem(1, new ItemStack(Items.COAL_BLOCK));
			inside(level, FaceType.BARREL).setItem(5, new ItemStack(Items.EMERALD, EMERALDS));
			inside(level, FaceType.BARREL).setItem(26, sword());

			peeledBlock(level, BLANK_FURNACE, Blocks.FURNACE).setItem(0, new ItemStack(Items.RAW_GOLD, GOLD));
			check(Faces.peel(level, BLANK_FURNACE, Direction.NORTH) == FaceType.FURNACE, "peeled a furnace");
			peeledBlock(level, BLANK_BARREL, Blocks.BARREL).setItem(3, sword());
			check(Faces.peel(level, BLANK_BARREL, Direction.NORTH) == FaceType.BARREL, "peeled a barrel");

			MobFaces.peel(spawn(EntityType.CREEPER, 0.5, 6.5, 180, true));
			MobFaces.peel(spawn(EntityType.ENDERMAN, 2.5, 6.5, 180, true));
			spawn(EntityType.SPIDER, 5.5, 6.5, 180, true);
			((TheBlank) spawn(ModContent.THE_BLANK, 8.5, 6.5, 180, true)).putOn(PlayerFaceItem.of(serverPlayer()));
			FaceOwner.change(serverPlayer(), null, true);

			var inventory = serverPlayer().getInventory();
			ItemStack block = new ItemStack(ModContent.PEELER), mob = new ItemStack(ModContent.PEELER);
			HeldFace.set(block, FaceType.SLIME);
			HeldFace.set(mob, MobFace.STRAY);
			inventory.setItem(0, block);
			inventory.setItem(1, mob);
			inventory.setItem(2, new ItemStack(ModContent.PEELER));
			inventory.setItem(3, PlayerFaceItem.of(serverPlayer()));
			for (FaceType type : FaceType.values()) {
				inventory.setItem(9 + type.ordinal(), ModContent.looseFace(type));
			}
			for (MobFace face : MobFace.values()) {
				inventory.setItem(9 + FaceType.values().length + face.ordinal(), ModContent.looseFace(face));
			}
			serverPlayer().setItemSlot(EquipmentSlot.HEAD, ModContent.looseFace(MobFace.SKELETON));
		}));
		after(1, () -> stand(0.5, GROUND, -1, 0, 0));
		shoot("u1-made");
		// Long enough for something to have been smelted, and for some experience to be waiting in the furnace.
		after(300, this::leaveWorld);
		after(20, () -> {
			check(true, "made a world");
			finish();
		});
	}

	private void open() {
		openTitleScreen();
		after(0, () -> Game.openWorld(client, WORLD));
		when("the older world", 2400, () -> {
			// The newest versions ask before they convert a world, and again before they open it.
			boolean backup = client.screen instanceof BackupConfirmScreen;
			if (backup || client.screen instanceof ConfirmScreen) {
				System.out.println("[DEMO] asked: " + client.screen.getTitle().getString());
				client.screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast).skip(backup ? 1 : 0).findFirst().orElseThrow()
					.onPress(/*? if >=26 {*//*new net.minecraft.client.input.KeyEvent(257, 0, 0/^? if >=26.4 {^//^, false^//^?}^/)*//*?}*/);
			}
			return inWorld();
		}, () -> System.out.println("[DEMO] opened in " + SharedConstants.getCurrentVersion()./*? if >=26 {*//*name*//*?} else {*/getName/*?}*/()));
	}

	/** What is in the chunks that are saved around the middle of the world, and on the player. */
	private void list() {
		open();
		for (int x = -32; x <= 160; x += 64) {
			int at = x;
			after(1, () -> stand(at, 100, 0, 0, 90));
			// Mobs arrive a little later than the chunks they are in.
			after(60, () -> onServer(level -> level.getEntities(EntityTypeTest.forClass(Mob.class), any -> true).forEach(mob -> {
				if (MobFaces.lost(mob) != null || mob instanceof TheBlank) {
					see("mob " + mob.getUUID() + " " + mob.getName().getString() + " lost " + MobFaces.lost(mob) + (mob instanceof TheBlank thief ? " wears " + thief.face().getHoverName().getString() : ""));
				}
			})));
		}
		after(1, () -> onServer(level -> {
			for (int x = -6; x <= 12; x++) {
				for (int z = -6; z <= 6; z++) {
					ChunkFaces faces = ChunkFaces.of(level.getChunk(x, z));
					if (faces != null) {
						faces.all().forEach((pos, sides) -> sides.forEach((side, face) -> see("face " + pos.toShortString().replace(" ", "") + " " + side + " " + face.type()
							+ (face.container() instanceof Container container ? " " + list(container) : ""))));
					}
					level.getChunk(x, z).getBlockEntities().forEach((pos, any) -> {
						if (any instanceof BlankBlockEntity) {
							see("blank block " + pos.toShortString().replace(" ", ""));
						}
					});
				}
			}
			see("player is faceless: " + Faceless.is(serverPlayer()) + ", wears " + serverPlayer().getItemBySlot(EquipmentSlot.HEAD));
			var inventory = serverPlayer().getInventory();
			for (int i = 0; i < inventory.getContainerSize(); i++) {
				if (!inventory.getItem(i).isEmpty()) {
					see("item " + i + " " + inventory.getItem(i).getHoverName().getString() + ", holds " + HeldFace.asItem(inventory.getItem(i)));
				}
			}
		}));
		after(1, this::leaveWorld);
		after(20, this::finish);
	}

	private static void see(String what) {
		System.out.println("[DEMO] SEE " + what);
	}

	private void check() {
		open();
		after(60, () -> stand(0.5, GROUND, -1, 0, 0));
		shoot("u2-upgraded");
		after(1, () -> onServer(level -> {
			for (FaceType type : FaceType.values()) {
				check(Faces.get(level, spot(type), Direction.NORTH) == type, "the " + type + " face is still on the wall");
			}
			Container furnace = inside(level, FaceType.FURNACE), barrel = inside(level, FaceType.BARREL);
			check(furnace.getItem(2).is(Items.IRON_INGOT) && furnace.getItem(0).getCount() + furnace.getItem(2).getCount() == IRON, "the furnace face has everything in it: " + list(furnace));
			check(holds(barrel.getItem(5), Items.EMERALD, EMERALDS) && isSword(barrel.getItem(26)), "so does the barrel face: " + list(barrel));

			List<Mob> mobs = level.getEntities(EntityTypeTest.forClass(Mob.class), any -> true).stream().map(Mob.class::cast).toList();
			check(find(mobs, EntityType.CREEPER, MobFace.CREEPER) && find(mobs, EntityType.ENDERMAN, MobFace.ENDERMAN) && find(mobs, EntityType.SPIDER, null), "the mobs that had been peeled still are, and the other isn't");
			check(mobs.stream().anyMatch(mob -> mob instanceof TheBlank thief && PlayerFaceItem.belongsTo(thief.face(), serverPlayer())), "The Blank still has the player's face");
			check(Faceless.is(serverPlayer()), "and the player still hasn't");

			var inventory = serverPlayer().getInventory();
			check(HeldFace.block(inventory.getItem(0)) == FaceType.SLIME && HeldFace.mob(inventory.getItem(0)) == null, "a Peeler still has a block's face on it");
			check(HeldFace.mob(inventory.getItem(1)) == MobFace.STRAY && HeldFace.block(inventory.getItem(1)) == null, "another has a mob's");
			//? if >=1.21
			check(defaced.Compat.oldData(inventory.getItem(0)) == null && defaced.Compat.oldData(inventory.getItem(1)) == null, "both in the way this version keeps them, or it couldn't show them");
			check(HeldFace.asItem(inventory.getItem(2)).isEmpty() && inventory.getItem(2).is(ModContent.PEELER), "and the third is empty");
			check(PlayerFaceItem.belongsTo(inventory.getItem(3), serverPlayer()), "the player's face is still theirs: " + inventory.getItem(3).getHoverName().getString());
			for (FaceType type : FaceType.values()) {
				check(holds(inventory.getItem(9 + type.ordinal()), ModContent.looseFace(type).getItem(), 1), "the loose " + type + " face is still in the inventory");
			}
			// There are more in newer versions. The oldest has nine.
			check(IntStream.range(0, MobFace.values().length).filter(i -> inventory.getItem(9 + FaceType.values().length + i).getItem() instanceof defaced.MobFaceItem).count() >= 9, "and so are the mob faces");
			check(serverPlayer().getItemBySlot(EquipmentSlot.HEAD).is(ModContent.looseFace(MobFace.SKELETON).getItem()), "the player is still wearing a skeleton's face");
		}));
		after(1, () -> {
			for (FaceType type : FaceType.values()) {
				check(ClientFaces.get(client.level, spot(type), Direction.NORTH) == type, "and the " + type + " face is on screen");
			}
			check(ClientFaces.at(spot(FaceType.FURNACE)).stream().allMatch(side -> side.active()), "with a fire in the furnace");
		});
		restore(BLANK_FURNACE, FaceType.FURNACE, inside -> holds(inside.getItem(0), Items.RAW_GOLD, GOLD));
		restore(BLANK_BARREL, FaceType.BARREL, inside -> isSword(inside.getItem(3)));
		after(20, this::leaveWorld);
		after(20, this::finish);
	}

	/** Gives a blank block its face back, looks inside, and peels it again for the next version. */
	private void restore(BlockPos pos, FaceType type, java.util.function.Predicate<Container> ok) {
		ItemStack[] first = {ItemStack.EMPTY};
		after(1, () -> {
			onServer(level -> first[0] = serverPlayer().getMainHandItem().copy());
			hold(ModContent.looseFace(type));
			stand(pos.getX() + 0.5, GROUND, pos.getZ() - 2, 0, 20);
		});
		after(10, () -> click(pos, Direction.NORTH));
		after(10, () -> onServer(level -> {
			boolean back = level.getBlockEntity(pos) instanceof Container inside && FaceType.from(level.getBlockState(pos)) == type;
			check(back && ok.test((Container) level.getBlockEntity(pos)), "the blank " + type + " turns back into one, with what was in it: "
				+ (back ? list((Container) level.getBlockEntity(pos)) : level.getBlockState(pos)));
			Direction side = Direction.stream().filter(any -> Faces.peel(level, pos, any) != null).findFirst().orElse(null);
			check(side != null && level.getBlockState(pos).is(ModContent.BLANK_BLOCK), "and can be peeled again");
			serverPlayer().setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, first[0]);
		}));
	}

	private static boolean find(List<Mob> mobs, EntityType<?> type, MobFace lost) {
		return mobs.stream().anyMatch(mob -> mob.getType() == type && MobFaces.lost(mob) == lost);
	}

	private static List<String> list(Container container) {
		return IntStream.range(0, container.getContainerSize()).mapToObj(container::getItem).filter(stack -> !stack.isEmpty())
			.map(stack -> stack.getCount() + " " + stack.getHoverName().getString()).toList();
	}
}
