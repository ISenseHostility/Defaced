//? if forge {
/*package skindeep.loader.forge;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.registries.RegisterEvent;
import skindeep.FaceInteractions;
import skindeep.FaceSync;
import skindeep.ModContent;
import skindeep.SkinDeep;
import skindeep.blank.TheBlank;

@Mod(SkinDeep.MOD_ID)
public final class SkinDeepForge {
	//? if >=1.21 {
	private static final net.minecraftforge.network.SimpleChannel CHANNEL = net.minecraftforge.network.ChannelBuilder.named(SkinDeep.id("main")).networkProtocolVersion(1).simpleChannel()
		.messageBuilder(FaceSync.class, 0, NetworkDirection.PLAY_TO_CLIENT)
		.encoder(FaceSync::write).decoder(FaceSync::read)
		.consumerMainThread((sync, context) -> skindeep.client.SkinDeepClient.receive(sync)).add();
	//?} else {
	private static final net.minecraftforge.network.simple.SimpleChannel CHANNEL =
		net.minecraftforge.network.NetworkRegistry.newSimpleChannel(SkinDeep.id("main"), () -> "1", "1"::equals, "1"::equals);

	static {
		CHANNEL.messageBuilder(FaceSync.class, 0, NetworkDirection.PLAY_TO_CLIENT)
			.encoder(FaceSync::write).decoder(FaceSync::read)
			.consumerMainThread((sync, context) -> skindeep.client.SkinDeepClient.receive(sync)).add();
	}
	//?}

	//? if >=26 {
	public SkinDeepForge(FMLJavaModLoadingContext context) {
		var bus = context.getModBusGroup();
		RegisterEvent.getBus(bus).addListener(SkinDeepForge::register);
		EntityAttributeCreationEvent.BUS.addListener(event -> event.put(ModContent.THE_BLANK, TheBlank.attributes().build()));
		SpawnPlacementRegisterEvent.BUS.addListener(SkinDeepForge::placeBlanks);
		BuildCreativeModeTabContentsEvent.BUS.addListener(SkinDeepForge::fillTabs);
		PlayerInteractEvent.RightClickBlock.BUS.addListener(SkinDeepForge::onUseBlock);
		PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(SkinDeepForge::onUseEntity);
		LevelEvent.PotentialSpawns.BUS.addListener(SkinDeepForge::spawnBesideZombies);
		if (FMLEnvironment.dist == Dist.CLIENT) {
			SkinDeepForgeClient.start(bus);
		}
	}
	//?} else {
	public SkinDeepForge() {
		var bus = FMLJavaModLoadingContext.get().getModEventBus();
		bus.addListener(SkinDeepForge::register);
		bus.addListener((EntityAttributeCreationEvent event) -> event.put(ModContent.THE_BLANK, TheBlank.attributes().build()));
		bus.addListener(SkinDeepForge::placeBlanks);
		bus.addListener(SkinDeepForge::fillTabs);
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(SkinDeepForge::onUseBlock);
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(SkinDeepForge::onUseEntity);
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(SkinDeepForge::spawnBesideZombies);
		if (FMLEnvironment.dist == Dist.CLIENT) {
			SkinDeepForgeClient.start(bus);
		}
	}
	//?}

	@SuppressWarnings("unchecked")
	public static Packet<? super ClientGamePacketListener> packet(FaceSync sync) {
		//? if >=1.21 {
		return NetworkDirection.PLAY_TO_CLIENT.<ClientGamePacketListener, Object>buildPacket(CHANNEL, sync);
		//?} else {
		return (Packet<? super ClientGamePacketListener>) CHANNEL.toVanillaPacket(sync, NetworkDirection.PLAY_TO_CLIENT);
		//?}
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void register(RegisterEvent event) {
		ResourceKey key = event.getRegistryKey();
		ModContent.forEach(key, (id, thing) -> event.register(key, id, () -> thing));
	}

	/^* A class of its own, because The Blank can't be made yet when the mod starts. ^/
	private static final class Spawn {
		/^* The game looks for this very object again before it goes ahead, so there has to be only one. ^/
		//? if >=26 {
		static final MobSpawnSettings.SpawnerData BLANK = new MobSpawnSettings.SpawnerData(ModContent.THE_BLANK, 1, 1);
		//?} else {
		static final MobSpawnSettings.SpawnerData BLANK = new MobSpawnSettings.SpawnerData(ModContent.THE_BLANK, 10, 1, 1);
		//?}
	}

	/^*
	 * The Blank is rare, and lives wherever zombies do. Zombies have a weight of 95 and endermen 10. Forge's own way to do this
	 * is a file with a biome modifier, but from 1.21 any mod that has one makes the game warn about experimental settings,
	 * and offer to back up, every time someone opens a world.
	 ^/
	private static void spawnBesideZombies(LevelEvent.PotentialSpawns event) {
		//? if >=26 {
		if (event.getMobCategory() == MobCategory.MONSTER && event.getSpawnerDataList().stream().anyMatch(spawn -> spawn.value().type() == EntityType.ZOMBIE)) {
			event.addSpawnerData(Spawn.BLANK, 10);
		}
		//?} else {
		if (event.getMobCategory() == MobCategory.MONSTER && event.getSpawnerDataList().stream().anyMatch(spawn -> spawn.type == EntityType.ZOMBIE)) {
			event.addSpawnerData(Spawn.BLANK);
		}
		//?}
	}

	private static void placeBlanks(SpawnPlacementRegisterEvent event) {
		event.register(ModContent.THE_BLANK, TheBlank.PLACEMENT, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
			SpawnPlacementRegisterEvent.Operation.REPLACE);
	}

	private static void fillTabs(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
			event.accept(ModContent.THE_BLANK_SPAWN_EGG);
		} else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
			ModContent.tools().forEach(event::accept);
		}
	}

	//? if >=26 {
	private static boolean onUseBlock(PlayerInteractEvent.RightClickBlock event) {
		InteractionResult result = FaceInteractions.onUseBlock(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
		event.setCancellationResult(result);
		return result != InteractionResult.PASS;
	}

	private static boolean onUseEntity(PlayerInteractEvent.EntityInteractSpecific event) {
		InteractionResult result = FaceInteractions.onUseEntity(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
		event.setCancellationResult(result);
		return result != InteractionResult.PASS;
	}
	//?} else {
	private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
		InteractionResult result = FaceInteractions.onUseBlock(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
		if (result != InteractionResult.PASS) {
			event.setCancellationResult(result);
			event.setCanceled(true);
		}
	}

	private static void onUseEntity(PlayerInteractEvent.EntityInteract event) {
		InteractionResult result = FaceInteractions.onUseEntity(event.getEntity(), event.getLevel(), event.getHand(), event.getTarget());
		if (result != InteractionResult.PASS) {
			event.setCancellationResult(result);
			event.setCanceled(true);
		}
	}
	//?}
}
*///?}
