package skindeep;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.phys.Vec3;

/** The 27 slots behind a barrel face. The lid is open for everyone to see while someone is looking inside. */
public final class FaceBarrel extends SimpleContainer implements FaceContainer {
	private final ServerLevel level;
	private final BlockPos pos;
	private final Direction side;
	private final Set<Player> viewers = new HashSet<>();
	private boolean takenDown;

	FaceBarrel(ServerLevel level, BlockPos pos, Direction side) {
		super(27);
		this.level = level;
		this.pos = pos.immutable();
		this.side = side;
	}

	@Override
	public boolean isActive() {
		return !viewers.isEmpty();
	}

	@Override
	public void startOpen(Player player) {
		if (!player.isSpectator() && viewers.add(player) && viewers.size() == 1) {
			lidMoved(SoundEvents.BARREL_OPEN);
		}
	}

	@Override
	public void stopOpen(Player player) {
		if (viewers.remove(player) && viewers.isEmpty()) {
			lidMoved(SoundEvents.BARREL_CLOSE);
		}
	}

	private void lidMoved(SoundEvent sound) {
		if (!takenDown) {
			Faces.changed(level, pos);
			Vec3 lid = Vec3.atCenterOf(pos).relative(side, 0.5);
			level.playSound(null, lid.x, lid.y, lid.z, sound, SoundSource.BLOCKS, 0.5F, level.random.nextFloat() * 0.1F + 0.9F);
		}
	}

	@Override
	public void setChanged() {
		super.setChanged();
		if (!takenDown) {
			level.getChunkAt(pos).setUnsaved(true);
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return !takenDown && player.canInteractWithBlock(pos, 4.0);
	}

	@Override
	public CompoundTag save() {
		return ContainerHelper.saveAllItems(new CompoundTag(), getItems(), level.registryAccess());
	}

	@Override
	public void load(CompoundTag saved) {
		ContainerHelper.loadAllItems(saved, getItems(), level.registryAccess());
	}

	@Override
	public void takeDown(BlockPos dropAt) {
		takenDown = true;
		Containers.dropContents(level, dropAt, this);
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
		return ChestMenu.threeRows(id, inventory, this);
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("item.skindeep.barrel_face");
	}
}
