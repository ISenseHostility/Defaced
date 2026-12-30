package defaced;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import defaced.blank.PlayerFaceItem;
import defaced.blank.TheBlank;

/**
 * Everything the mod adds to the game's registries. This class must not be touched before the registries are open for
 * additions, which is when each loader calls {@link #forEach}.
 */
public final class ModContent {
	private static final Map<ResourceKey<?>, Map<ResourceLocation, Object>> CONTENT = new LinkedHashMap<>();

	//? if >=1.21 {
	public static final net.minecraft.core.component.DataComponentType<FaceType> HELD_FACE = add(Registries.DATA_COMPONENT_TYPE, "held_face",
		net.minecraft.core.component.DataComponentType.<FaceType>builder().persistent(FaceType.CODEC).networkSynchronized(Compat.byId(FaceType.values())).build());
	public static final net.minecraft.core.component.DataComponentType<MobFace> HELD_MOB_FACE = add(Registries.DATA_COMPONENT_TYPE, "held_mob_face",
		net.minecraft.core.component.DataComponentType.<MobFace>builder().persistent(MobFace.CODEC).networkSynchronized(Compat.byId(MobFace.values())).build());
	//?}

	public static final Block BLANK_BLOCK = add(Registries.BLOCK, "blank_block", new BlankBlock(blockProperties("blank_block")
		.mapColor(MapColor.TERRACOTTA_WHITE).strength(1.0F).sound(SoundType.PACKED_MUD).noLootTable()));
	public static final BlockEntityType<BlankBlockEntity> BLANK_BLOCK_ENTITY = add(Registries.BLOCK_ENTITY_TYPE, "blank_block",
		//? if >=26 && fabric {
		/*net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(BlankBlockEntity::new, BLANK_BLOCK).build());
		*///?} elif >=26 {
		/*new BlockEntityType<>(BlankBlockEntity::new, java.util.Set.of(BLANK_BLOCK)));
		*///?} else {
		BlockEntityType.Builder.of(BlankBlockEntity::new, BLANK_BLOCK).build(null));
		//?}

	public static final EntityType<TheBlank> THE_BLANK = add(Registries.ENTITY_TYPE, "the_blank",
		EntityType.Builder.<TheBlank>of(TheBlank::new, MobCategory.MONSTER).sized(0.6F, 1.8F)
			//? if >=1.21
			.eyeHeight(1.62F)
			.clientTrackingRange(8)
			//? if >=26 {
			/*.notInPeaceful().build(ResourceKey.create(Registries.ENTITY_TYPE, Defaced.id("the_blank"))));
			*///?} else {
			.build("the_blank"));
			//?}

	private static final Map<FaceType, Item> LOOSE_FACES = new EnumMap<>(FaceType.class);
	private static final Map<MobFace, Item> LOOSE_MOB_FACES = new EnumMap<>(MobFace.class);

	public static final Item PEELER = item("peeler", 1, PeelerItem::new);
	public static final Item THE_BLANK_SPAWN_EGG = item("the_blank_spawn_egg", 64,
		//? if >=26.4 {
		/*properties -> new SpawnEggItem(properties.spawns(THE_BLANK).dispensed(net.minecraft.core.dispenser.DispenseBehaviorIds.SPAWN_EGG)));
		*///?} elif >=26 {
		/*properties -> new SpawnEggItem(properties.spawnEgg(THE_BLANK)));
		*///?} else {
		properties -> new SpawnEggItem(THE_BLANK, 0xDECDBE, 0xAE8F80, properties));
		//?}
	/** Fire resistant so that a Blank dying in lava can't destroy someone's face. */
	public static final Item PLAYER_FACE = item("player_face", 1, properties -> new PlayerFaceItem(properties.fireResistant()));

	static {
		for (FaceType type : FaceType.values()) {
			LOOSE_FACES.put(type, item(type.getSerializedName() + "_face", 64, properties -> new FaceItem(type, properties)));
		}
		for (MobFace face : MobFace.values()) {
			LOOSE_MOB_FACES.put(face, item(face.getSerializedName() + "_face", 1, properties -> new MobFaceItem(face, properties
				//? if >=26
				/*.equippable(net.minecraft.world.entity.EquipmentSlot.HEAD)*/
			)));
		}
	}

	/** The game has these too, but it doesn't share them in every version. */
	public static final ResourceKey<CreativeModeTab> SPAWN_EGGS_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Defaced.vanilla("spawn_eggs"));
	public static final ResourceKey<CreativeModeTab> TOOLS_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Defaced.vanilla("tools_and_utilities"));

	private ModContent() {
	}

	private static <R, T extends R> T add(ResourceKey<? extends Registry<R>> registry, String name, T thing) {
		CONTENT.computeIfAbsent(registry, r -> new LinkedHashMap<>()).put(Defaced.id(name), thing);
		return thing;
	}

	private static <T extends Item> T item(String name, int stacksTo, Function<Item.Properties, T> create) {
		Item.Properties properties = new Item.Properties().stacksTo(stacksTo);
		//? if >=26
		/*properties.setId(ResourceKey.create(Registries.ITEM, Defaced.id(name)));*/
		return add(Registries.ITEM, name, create.apply(properties));
	}

	private static BlockBehaviour.Properties blockProperties(String name) {
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of();
		//? if >=26
		/*properties.setId(ResourceKey.create(Registries.BLOCK, Defaced.id(name)));*/
		return properties;
	}

	/** Goes through everything there is for one registry. */
	public static void forEach(ResourceKey<?> registry, BiConsumer<ResourceLocation, Object> action) {
		CONTENT.getOrDefault(registry, Map.of()).forEach(action);
	}

	/** Goes through every registry that the mod adds something to. */
	public static Iterable<ResourceKey<?>> registries() {
		return CONTENT.keySet();
	}

	public static ItemStack looseFace(FaceType type) {
		return new ItemStack(LOOSE_FACES.get(type));
	}

	public static ItemStack looseFace(MobFace face) {
		return new ItemStack(LOOSE_MOB_FACES.get(face));
	}

	/** What goes in the creative inventory next to vanilla's tools. */
	public static List<Item> tools() {
		List<Item> tools = new ArrayList<>(List.of(PEELER));
		tools.addAll(LOOSE_FACES.values());
		tools.addAll(LOOSE_MOB_FACES.values());
		return tools;
	}
}
