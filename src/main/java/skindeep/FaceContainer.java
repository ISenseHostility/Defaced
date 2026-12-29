package skindeep;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.MenuProvider;

/** What is behind a face that holds things. The level doesn't know about it, so {@link Faces} looks after it. */
public interface FaceContainer extends MenuProvider {
	/** Whether it looks different from usual: a furnace that is burning, or a barrel that someone has open. */
	boolean isActive();

	CompoundTag saveContents();

	void loadContents(CompoundTag saved);

	/** Drops everything inside and closes any open screens. */
	void takeDown(BlockPos dropAt);
}
