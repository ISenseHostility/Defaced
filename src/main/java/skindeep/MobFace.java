package skindeep;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.function.IntFunction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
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
	BOGGED("bogged", EntityType.BOGGED, Kin.SKELETONS),
	SPIDER("spider", EntityType.SPIDER, Kin.SPIDERS),
	CAVE_SPIDER("cave_spider", EntityType.CAVE_SPIDER, Kin.SPIDERS),
	ENDERMAN("enderman", EntityType.ENDERMAN, Kin.ENDERMEN);

	private enum Kin {
		CREEPERS(EntityType.CREEPER),
		ZOMBIES(EntityType.ZOMBIE, EntityType.HUSK, EntityType.DROWNED, EntityType.ZOMBIE_VILLAGER),
		SKELETONS(EntityType.SKELETON, EntityType.STRAY, EntityType.BOGGED, EntityType.WITHER_SKELETON),
		SPIDERS(EntityType.SPIDER, EntityType.CAVE_SPIDER),
		ENDERMEN(EntityType.ENDERMAN);

		private final EntityType<?>[] members;

		Kin(EntityType<?>... members) {
			this.members = members;
		}
	}

	public static final Codec<MobFace> CODEC = StringRepresentable.fromEnum(MobFace::values);
	private static final IntFunction<MobFace> BY_ID = ByIdMap.continuous(MobFace::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO);
	public static final StreamCodec<ByteBuf, MobFace> STREAM_CODEC = ByteBufCodecs.idMapper(BY_ID, MobFace::ordinal);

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
