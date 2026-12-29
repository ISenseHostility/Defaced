package skindeep.furnace;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.Vec3;
import skindeep.Compat;
import skindeep.FaceContainer;
import skindeep.Faces;

/**
 * A real furnace that lives behind a face instead of in a block. It reuses vanilla's furnace, so recipes, fuel,
 * experience and the screen all behave normally. The level doesn't know about it, so {@link Faces} ticks it.
 */
public final class FaceFurnace extends FurnaceBlockEntity implements FaceContainer {
	private final ServerLevel serverLevel;
	private final Direction side;
	private boolean takenDown;

	public FaceFurnace(ServerLevel level, BlockPos pos, Direction side) {
		super(pos.immutable(), Blocks.FURNACE.defaultBlockState());
		this.serverLevel = level;
		this.side = side;
		setLevel(level);
	}

	@Override
	public boolean isActive() {
		return dataAccess.get(DATA_LIT_TIME) > 0;
	}

	public void tick() {
		boolean wasBurning = isActive();
		AbstractFurnaceBlockEntity.serverTick(serverLevel, worldPosition, getBlockState(), this);
		if (isActive()) {
			Compat.markUnsaved(serverLevel, worldPosition);
			if (serverLevel.getRandom().nextInt(12) == 0) {
				Vec3 front = Vec3.atCenterOf(worldPosition).relative(side, 0.55);
				serverLevel.sendParticles(ParticleTypes.SMOKE, front.x, front.y, front.z, 1, 0.1, 0.1, 0.1, 0.0);
				serverLevel.sendParticles(ParticleTypes.FLAME, front.x, front.y - 0.2, front.z, 1, 0.1, 0.0, 0.1, 0.0);
			}
		}
		if (wasBurning != isActive()) {
			Faces.changed(serverLevel, worldPosition);
		}
	}

	@Override
	public CompoundTag saveContents() {
		return saveWithoutMetadata(/*? if >=1.21 {*/serverLevel.registryAccess()/*?}*/);
	}

	@Override
	public void loadContents(CompoundTag saved) {
		Compat.load(this, saved, serverLevel);
	}

	@Override
	public void takeDown(BlockPos dropAt) {
		takenDown = true;
		Containers.dropContents(serverLevel, dropAt, this);
		getRecipesToAwardAndPopExperience(serverLevel, Vec3.atCenterOf(dropAt));
	}

	@Override
	public boolean stillValid(Player player) {
		return !takenDown && Compat.canReach(player, worldPosition);
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("item.skindeep.furnace_face");
	}
}
