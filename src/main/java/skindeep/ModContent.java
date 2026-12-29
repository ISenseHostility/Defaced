package skindeep;

import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import skindeep.blank.PlayerFaceItem;
import skindeep.blank.TheBlank;

public final class ModContent {
	public static final AttachmentType<ChunkFaces> CHUNK_FACES = AttachmentRegistry.createPersistent(SkinDeep.id("faces"), ChunkFaces.CODEC);

	/** Set on a mob whose face has been peeled off. Copying "on death" also covers mobs that turn into others, so they can't grow a new one. */
	public static final AttachmentType<MobFace> LOST_FACE = AttachmentRegistry.create(SkinDeep.id("lost_face"),
		builder -> builder.persistent(MobFace.CODEC).copyOnDeath().syncWith(MobFace.STREAM_CODEC, AttachmentSyncPredicate.all()));

	/** Set on a player whose face has been stolen. Not copied on death, so respawning gives them a new one. */
	public static final AttachmentType<Boolean> FACELESS = AttachmentRegistry.create(SkinDeep.id("faceless"),
		builder -> builder.persistent(Codec.BOOL).syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.all()));

	public static final DataComponentType<FaceType> HELD_FACE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, SkinDeep.id("held_face"),
		DataComponentType.<FaceType>builder().persistent(FaceType.CODEC).networkSynchronized(FaceType.STREAM_CODEC).build());

	public static final DataComponentType<MobFace> HELD_MOB_FACE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, SkinDeep.id("held_mob_face"),
		DataComponentType.<MobFace>builder().persistent(MobFace.CODEC).networkSynchronized(MobFace.STREAM_CODEC).build());

	public static final Block BLANK_BLOCK = Registry.register(BuiltInRegistries.BLOCK, SkinDeep.id("blank_block"),
		new BlankBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(1.0F).sound(SoundType.PACKED_MUD).noLootTable()));

	public static final BlockEntityType<BlankBlockEntity> BLANK_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
		SkinDeep.id("blank_block"), BlockEntityType.Builder.of(BlankBlockEntity::new, BLANK_BLOCK).build(null));

	public static final Item PEELER = Registry.register(BuiltInRegistries.ITEM, SkinDeep.id("peeler"), new PeelerItem(new Item.Properties().stacksTo(1)));

	public static final EntityType<TheBlank> THE_BLANK = Registry.register(BuiltInRegistries.ENTITY_TYPE, SkinDeep.id("the_blank"),
		FabricEntityType.Builder.createMob(TheBlank::new, MobCategory.MONSTER, mob -> mob.defaultAttributes(TheBlank::attributes)
				.spawnRestriction(SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules))
			.sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(8).build(null));

	public static final Item THE_BLANK_SPAWN_EGG = Registry.register(BuiltInRegistries.ITEM, SkinDeep.id("the_blank_spawn_egg"),
		new SpawnEggItem(THE_BLANK, 0xDECDBE, 0xAE8F80, new Item.Properties()));

	/** Fire resistant so that a Blank dying in lava can't destroy someone's face. */
	public static final Item PLAYER_FACE = Registry.register(BuiltInRegistries.ITEM, SkinDeep.id("player_face"),
		new PlayerFaceItem(new Item.Properties().stacksTo(1).fireResistant()));

	private static final Map<FaceType, Item> LOOSE_FACES = new EnumMap<>(FaceType.class);
	private static final Map<MobFace, Item> LOOSE_MOB_FACES = new EnumMap<>(MobFace.class);

	static {
		for (FaceType type : FaceType.values()) {
			LOOSE_FACES.put(type, Registry.register(BuiltInRegistries.ITEM, SkinDeep.id(type.getSerializedName() + "_face"),
				new FaceItem(type, new Item.Properties())));
		}
		for (MobFace face : MobFace.values()) {
			LOOSE_MOB_FACES.put(face, Registry.register(BuiltInRegistries.ITEM, SkinDeep.id(face.getSerializedName() + "_face"),
				new MobFaceItem(face, new Item.Properties().stacksTo(1))));
		}
	}

	private ModContent() {
	}

	public static ItemStack looseFace(FaceType type) {
		return new ItemStack(LOOSE_FACES.get(type));
	}

	public static ItemStack looseFace(MobFace face) {
		return new ItemStack(LOOSE_MOB_FACES.get(face));
	}

	static void register() {
		// Rare, wherever zombies live. Zombies have a weight of 95 and endermen 10.
		BiomeModifications.addSpawn(BiomeSelectors.spawnsOneOf(EntityType.ZOMBIE), MobCategory.MONSTER, THE_BLANK, 10, 1, 1);
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> entries.accept(THE_BLANK_SPAWN_EGG));
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
			entries.accept(PEELER);
			LOOSE_FACES.values().forEach(entries::accept);
			LOOSE_MOB_FACES.values().forEach(entries::accept);
		});
	}
}
