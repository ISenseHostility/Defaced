//? if fabric {
package skindeep.loader.fabric;

import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import skindeep.FaceInteractions;
import skindeep.ModContent;
import skindeep.blank.TheBlank;

public final class SkinDeepFabric implements ModInitializer {
	//? if <1.21
	/*public static final net.minecraft.resources.ResourceLocation FACES = skindeep.SkinDeep.id("faces");*/

	@Override
	public void onInitialize() {
		ModContent.registries().forEach(SkinDeepFabric::register);
		//? if >=26 {
		/*net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay().register(skindeep.FaceSync.TYPE, skindeep.FaceSync.STREAM_CODEC);
		*///?} elif >=1.21
		net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(skindeep.FaceSync.TYPE, skindeep.FaceSync.STREAM_CODEC);
		UseBlockCallback.EVENT.register(FaceInteractions::onUseBlock);
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> FaceInteractions.onUseEntity(player, level, hand, entity));

		FabricDefaultAttributeRegistry.register(ModContent.THE_BLANK, TheBlank.attributes());
		SpawnPlacements.register(ModContent.THE_BLANK, TheBlank.PLACEMENT, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
		// Rare, wherever zombies live. Zombies have a weight of 95 and endermen 10.
		BiomeModifications.addSpawn(BiomeSelectors.spawnsOneOf(EntityType.ZOMBIE), MobCategory.MONSTER, ModContent.THE_BLANK, 10, 1, 1);

		inTab(CreativeModeTabs.SPAWN_EGGS, List.of(ModContent.THE_BLANK_SPAWN_EGG));
		inTab(CreativeModeTabs.TOOLS_AND_UTILITIES, ModContent.tools());
	}

	private static void inTab(ResourceKey<CreativeModeTab> tab, List<Item> items) {
		//? if >=26 {
		/*net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.modifyOutputEvent(tab).register(entries -> items.forEach(entries::accept));
		*///?} else
		net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> items.forEach(entries::accept));
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void register(ResourceKey<?> key) {
		Registry registry = BuiltInRegistries.REGISTRY./*? if >=26 {*//*getValue(key.identifier())*//*?} else {*/get(key.location())/*?}*/;
		ModContent.forEach(key, (id, thing) -> Registry.register(registry, id, thing));
	}
}
//?}
