package skindeep;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** The face on a Peeler's blade, from a block or from a mob but never both. */
public final class HeldFace {
	private HeldFace() {
	}

	@Nullable
	public static FaceType block(ItemStack peeler) {
		//? if >=1.21 {
		if (peeler.has(ModContent.HELD_FACE)) {
			return peeler.get(ModContent.HELD_FACE);
		}
		//?}
		return read(peeler, "held_face", FaceType.CODEC);
	}

	@Nullable
	public static MobFace mob(ItemStack peeler) {
		//? if >=1.21 {
		if (peeler.has(ModContent.HELD_MOB_FACE)) {
			return peeler.get(ModContent.HELD_MOB_FACE);
		}
		//?}
		return read(peeler, "held_mob_face", MobFace.CODEC);
	}

	public static void set(ItemStack peeler, FaceType face) {
		//? if >=1.21 {
		peeler.set(ModContent.HELD_FACE, face);
		//?} else {
		/*peeler.getOrCreateTag().putString("held_face", face.getSerializedName());
		*///?}
	}

	public static void set(ItemStack peeler, MobFace face) {
		//? if >=1.21 {
		peeler.set(ModContent.HELD_MOB_FACE, face);
		//?} else {
		/*peeler.getOrCreateTag().putString("held_mob_face", face.getSerializedName());
		*///?}
	}

	public static void clear(ItemStack peeler) {
		//? if >=1.21 {
		peeler.remove(ModContent.HELD_FACE);
		peeler.remove(ModContent.HELD_MOB_FACE);
		net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA, peeler, data -> {
			data.remove("held_face");
			data.remove("held_mob_face");
		});
		//?} else {
		/*peeler.removeTagKey("held_face");
		peeler.removeTagKey("held_mob_face");
		*///?}
	}

	//? if >=1.21 {
	/** Moves a face that was peeled in 1.20.1 to where newer versions of the game keep it. They can't show it otherwise. */
	static void bringUpToDate(ItemStack peeler) {
		if (Compat.oldData(peeler) == null) {
			return;
		}
		FaceType block = block(peeler);
		MobFace mob = mob(peeler);
		if (block != null) {
			clear(peeler);
			set(peeler, block);
		} else if (mob != null) {
			clear(peeler);
			set(peeler, mob);
		}
	}
	//?}

	/** The face on the blade as an item. Empty if there is none. */
	public static ItemStack asItem(ItemStack peeler) {
		FaceType block = block(peeler);
		if (block != null) {
			return ModContent.looseFace(block);
		}
		MobFace mob = mob(peeler);
		return mob == null ? ItemStack.EMPTY : ModContent.looseFace(mob);
	}

	/** Without components, which is how the oldest versions of the game do it. */
	@Nullable
	private static <T> T read(ItemStack peeler, String key, Codec<T> codec) {
		CompoundTag data = Compat.oldData(peeler);
		return data == null || !data.contains(key) ? null : codec.parse(NbtOps.INSTANCE, data.get(key)).result().orElse(null);
	}
}
