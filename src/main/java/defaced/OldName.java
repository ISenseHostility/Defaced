package defaced;

import defaced.loader.Mods;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

/**
 * This mod used to be called Skin Deep, and worlds from then are full of that name: in their blocks, mobs, items and faces.
 * Everything that is read from a save passes through here first, so the rest of the mod never sees it.
 */
public final class OldName {
	private static final String OLD = "skindeep", NEW = Defaced.MOD_ID;
	/** Someone else may use that name now. Whatever has it is theirs then. */
	private static final boolean TAKEN = Mods.isInstalled(OLD);

	private OldName() {
	}

	/** Changes the names in this tag, however deep, and returns it. */
	@Nullable
	public static CompoundTag replaceIn(@Nullable CompoundTag tag) {
		if (tag != null && !TAKEN) {
			replace(tag);
		}
		return tag;
	}

	private static void replace(Tag tag) {
		if (tag instanceof CompoundTag compound) {
			List<String> old = null;
			for (String key : compound./*? if >=26 {*//*keySet*//*?} else {*/getAllKeys/*?}*/()) {
				Tag value = compound.get(key);
				if (isOld(value)) {
					// Not a new key, so this is fine halfway through all of them.
					compound.put(key, renamed(value));
				} else {
					replace(value);
				}
				if (isOld(key)) {
					old = old == null ? new ArrayList<>() : old;
					old.add(key);
				}
			}
			if (old != null) {
				for (String key : old) {
					compound.put(renamed(key), compound.get(key));
					compound.remove(key);
				}
			}
		} else if (tag instanceof ListTag list && !list.isEmpty() && mayHaveNames(list.get(0))) {
			for (int i = 0; i < list.size(); i++) {
				Tag value = list.get(i);
				if (isOld(value)) {
					list.set(i, renamed(value));
				} else {
					replace(value);
				}
			}
		}
	}

	/** Saves have long lists of numbers. */
	private static boolean mayHaveNames(Tag tag) {
		return tag instanceof StringTag || tag instanceof CompoundTag || tag instanceof ListTag;
	}

	private static boolean isOld(@Nullable Tag tag) {
		return tag instanceof StringTag string && isOld(text(string));
	}

	private static boolean isOld(String name) {
		return name.startsWith(OLD) && name.startsWith(":", OLD.length());
	}

	private static StringTag renamed(Tag tag) {
		return StringTag.valueOf(renamed(text((StringTag) tag)));
	}

	private static String renamed(String name) {
		return NEW + name.substring(OLD.length());
	}

	private static String text(StringTag tag) {
		return tag./*? if >=26 {*//*value*//*?} else {*/getAsString/*?}*/();
	}
}
