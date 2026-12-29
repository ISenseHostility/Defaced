package skindeep.test;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import skindeep.Compat;

/** Builds something, walks away and comes back, in a world with no faces in it. What was built used to be lost. */
public class SavingDemo extends Script {
	/** Well away from the world spawn, where chunks never unload. */
	private static final BlockPos FIRST = new BlockPos(1000, GROUND, 1000);
	private static final BlockPos SECOND = FIRST.above();

	public SavingDemo() {
		super("saving");
	}

	@Override
	protected void script() {
		openFlatWorld();
		after(1, () -> stand(1000.5, GROUND, 996.5, 0, 0));
		when("the building site to load", 600, () -> client.level.isLoaded(FIRST) && isLoaded(), () -> { });
		after(20, () -> build(FIRST, Blocks.GOLD_BLOCK));
		// Vanilla autosaves a changed chunk soon after, and then not again for ten seconds. What is built in that gap is
		// only kept by the save that happens when the chunk unloads.
		when("the first block to be autosaved", 600, () -> onDisk("gold_block"), () -> {
			build(SECOND, Blocks.DIAMOND_BLOCK);
			stand(5000.5, GROUND, 0.5, 0, 0);
		});
		when("the chunk to unload", 600, () -> !isLoaded(), () -> { });
		when("both blocks to be written", 600, () -> onDisk("gold_block") && onDisk("diamond_block"), () -> {
			check(onDisk("gold_block"), "the first block is in the saved world");
			check(onDisk("diamond_block"), "so is the one placed just before leaving");
			stand(1000.5, GROUND, 996.5, 0, 0);
		});
		when("the chunk to come back", 600, () -> client.level.isLoaded(FIRST) && client.level.getBlockState(FIRST).is(Blocks.GOLD_BLOCK), () -> { });
		after(20, () -> {
			check(client.level.getBlockState(SECOND).is(Blocks.DIAMOND_BLOCK), "and it is still there on coming back");
			finish();
		});
	}

	/** Has to be asked on the server's own thread: from any other, vanilla always says no. */
	private boolean isLoaded() {
		boolean[] loaded = new boolean[1];
		onServer(level -> loaded[0] = level.getChunkSource().getChunkNow(FIRST.getX() >> 4, FIRST.getZ() >> 4) != null);
		return loaded[0];
	}

	private ServerLevel server() {
		return client.getSingleplayerServer().overworld();
	}

	private void build(BlockPos pos, Block block) {
		onServer(level -> level.setBlockAndUpdate(pos, block.defaultBlockState()));
	}

	private boolean onDisk(String block) {
		return server().getChunkSource().chunkMap.read(Compat.chunkAt(FIRST)).join().map(chunk -> chunk.toString().contains(block)).orElse(false);
	}
}
