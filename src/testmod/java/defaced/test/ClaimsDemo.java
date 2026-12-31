package defaced.test;

import defaced.FaceType;
import defaced.Faces;
import defaced.HeldFace;
import defaced.ModContent;
import defaced.loader.Mods;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Tries to peel and stick faces on land that someone else has claimed. Only for a game that also has Open Parties and Claims, or YAWP. */
public class ClaimsDemo extends Script {
	private static final BlockPos THEIRS = new BlockPos(8, GROUND, 8), FREE = new BlockPos(88, GROUND, 8);

	private static final List<String> REGION = List.of(
		"yawp dim minecraft:overworld create local theirs Cuboid 0 -64 0 15 100 15",
		"yawp local minecraft:overworld theirs add flag use-blocks",
		"yawp local minecraft:overworld theirs info");

	public ClaimsDemo() {
		super("claims");
	}

	@Override
	protected void script() {
		openFlatWorld();
		after(40, () -> onServer(level -> {
			for (BlockPos pos : List.of(THEIRS, FREE)) {
				level.setBlockAndUpdate(pos, Blocks.FURNACE.defaultBlockState());
				level.setBlockAndUpdate(pos.east(2), Blocks.STONE.defaultBlockState());
			}
		}));
		after(1, () -> stand(8.5, GROUND, 5.5, 0, 20));
		after(40, () -> { });
		for (String command : Mods.isInstalled("yawp") ? REGION : List.of("oclaims server claim")) {
			after(10, () -> client.getConnection().sendCommand(command));
		}
		after(20, () -> onServer(level -> serverPlayer().setGameMode(GameType.SURVIVAL)));
		attempt(THEIRS, false);
		attempt(FREE, true);
		after(5, this::finish);
	}

	private void attempt(BlockPos furnace, boolean allowed) {
		BlockPos stone = furnace.east(2);
		String where = allowed ? " on free land" : " on land that isn't yours";
		after(5, () -> {
			stand(furnace.getX() + 1.5, GROUND, furnace.getZ() - 2.5, 0, 20);
			hold(ItemStack.EMPTY);
		});
		// Has nothing to do with this mod: it shows that the land really is protected.
		after(20, () -> click(furnace, Direction.NORTH));
		after(20, () -> {
			onServer(level -> check((serverPlayer().containerMenu != serverPlayer().inventoryMenu) == allowed, (allowed ? "opens a furnace" : "can't open a furnace") + where));
			client.player.closeContainer();
			hold(new ItemStack(ModContent.PEELER));
		});
		after(20, () -> click(furnace, Direction.NORTH));
		after(20, () -> onServer(level -> {
			check(level.getBlockState(furnace).is(Blocks.FURNACE) != allowed, (allowed ? "peels a furnace" : "doesn't peel a furnace") + where);
			check(HeldFace.asItem(serverPlayer().getMainHandItem()).isEmpty() != allowed, "and the Peeler is " + (allowed ? "loaded" : "still empty"));
		}));
		after(1, () -> {
			ItemStack loaded = new ItemStack(ModContent.PEELER);
			HeldFace.set(loaded, FaceType.BARREL);
			hold(loaded);
		});
		after(20, () -> click(stone, Direction.NORTH));
		after(20, () -> onServer(level -> {
			check((Faces.get(level, stone, Direction.NORTH) == FaceType.BARREL) == allowed, (allowed ? "sticks a face" : "doesn't stick a face") + where);
			check(HeldFace.asItem(serverPlayer().getMainHandItem()).isEmpty() == allowed, "and the Peeler is " + (allowed ? "empty" : "still loaded"));
		}));
	}
}
