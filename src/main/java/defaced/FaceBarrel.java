package defaced;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The 27 slots behind a barrel face. The lid is open for everyone to see while someone is looking inside. */
public final class FaceBarrel extends SimpleContainer implements FaceContainer {
	private final ServerLevel level;
	private final BlockPos pos;
	private final Direction side;
	private final Set<Object> viewers = new HashSet<>();
	private boolean loading;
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
	public void startOpen(/*? if >=26 {*//*net.minecraft.world.entity.ContainerUser*//*?} else {*/Player/*?}*/ user) {
		if (!((Entity) user).isSpectator() && viewers.add(user) && viewers.size() == 1) {
			lidMoved(SoundEvents.BARREL_OPEN);
		}
	}

	@Override
	public void stopOpen(/*? if >=26 {*//*net.minecraft.world.entity.ContainerUser*//*?} else {*/Player/*?}*/ user) {
		if (viewers.remove(user) && viewers.isEmpty()) {
			lidMoved(SoundEvents.BARREL_CLOSE);
		}
	}

	private void lidMoved(SoundEvent sound) {
		if (!takenDown) {
			Faces.changed(level, pos);
			Vec3 lid = Vec3.atCenterOf(pos).relative(side, 0.5);
			level.playSound(null, lid.x, lid.y, lid.z, sound, SoundSource.BLOCKS, 0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F);
		}
	}

	@Override
	public void setChanged() {
		super.setChanged();
		// While it is loading, so is its chunk. Asking for that chunk now would make the game wait for itself.
		if (!takenDown && !loading) {
			Compat.markUnsaved(level, pos);
			Faces.contentsChanged(level, pos);
		}
	}

	@Override
	public boolean stillValid(Player player) {
		return !takenDown && Compat.canReach(player, pos);
	}

	private NonNullList<ItemStack> slots() {
		NonNullList<ItemStack> items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
		for (int slot = 0; slot < items.size(); slot++) {
			items.set(slot, getItem(slot));
		}
		return items;
	}

	@Override
	public CompoundTag saveContents() {
		return Compat.saveItems(slots(), level);
	}

	@Override
	public void loadContents(CompoundTag saved) {
		NonNullList<ItemStack> items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
		Compat.loadItems(saved, items, level);
		loading = true;
		for (int slot = 0; slot < items.size(); slot++) {
			setItem(slot, items.get(slot));
		}
		loading = false;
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
		return Component.translatable("item.defaced.barrel_face");
	}
}
