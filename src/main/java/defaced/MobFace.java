package defaced;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/** A mob's face. Wearing one fools that mob and its close relatives. */
public enum MobFace implements StringRepresentable {
	CREEPER("creeper", EntityType.CREEPER, Kin.CREEPERS),
	ZOMBIE("zombie", EntityType.ZOMBIE, Kin.ZOMBIES),
	HUSK("husk", EntityType.HUSK, Kin.ZOMBIES),
	DROWNED("drowned", EntityType.DROWNED, Kin.ZOMBIES),
	SKELETON("skeleton", EntityType.SKELETON, Kin.SKELETONS),
	STRAY("stray", EntityType.STRAY, Kin.SKELETONS),
	//? if >=1.21
	BOGGED("bogged", EntityType.BOGGED, Kin.SKELETONS),
	SPIDER("spider", EntityType.SPIDER, Kin.SPIDERS),
	CAVE_SPIDER("cave_spider", EntityType.CAVE_SPIDER, Kin.SPIDERS),
	ENDERMAN("enderman", EntityType.ENDERMAN, Kin.ENDERMEN),
	//? if >=26
	/*PARCHED("parched", EntityType.PARCHED, Kin.SKELETONS),*/
	//? if >=26.4
	/*FROSTBITE("frostbite", EntityType.FROSTBITE, Kin.ZOMBIES),*/
	;

	private enum Kin {
		CREEPERS(EntityType.CREEPER),
		ZOMBIES(EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED, EntityType.ZOMBIE_VILLAGER/*? if >=26.4 {*//*, EntityType.FROSTBITE*//*?}*/),
		SKELETONS(EntityType.SKELETON, EntityType.STRAY, /*? if >=1.21 {*/EntityType.BOGGED, /*?}*//*? if >=26 {*//*EntityType.PARCHED, *//*?}*/EntityType.WITHER_SKELETON),
		SPIDERS(EntityType.SPIDER, EntityType.CAVE_SPIDER),
		ENDERMEN(EntityType.ENDERMAN);

		private final EntityType<?>[] members;

		Kin(EntityType<?>... members) {
			this.members = members;
		}
	}

	public static final Codec<MobFace> CODEC = StringRepresentable.fromEnum(MobFace::values);

	private final String name;
	private final EntityType<?> mob;
	private final Kin kin;

	MobFace(String name, EntityType<?> mob, Kin kin) {
		this.name = name;
		this.mob = mob;
		this.kin = kin;
	}

	/** The face this kind of mob has, or null if it can't be peeled. */
	@Nullable
	public static MobFace of(EntityType<?> type) {
		for (MobFace face : values()) {
			if (face.mob == type) {
				return face;
			}
		}
		return null;
	}

	public EntityType<?> mob() {
		return mob;
	}

	public boolean fools(EntityType<?> type) {
		for (EntityType<?> member : kin.members) {
			if (member == type) {
				return true;
			}
		}
		return false;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
