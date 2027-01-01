//? if forge {
/*package defaced.loader.forge;

import defaced.Defaced;
import defaced.FaceInteractions;
import defaced.FaceSync;
import defaced.ModContent;
import defaced.blank.TheBlank;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;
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

@Mod(Defaced.MOD_ID)
public final class DefacedForge {
	//? if >=1.21 {
	private static final net.minecraftforge.network.SimpleChannel CHANNEL = net.minecraftforge.network.ChannelBuilder.named(Defaced.id("main")).networkProtocolVersion(1).simpleChannel()
		.messageBuilder(FaceSync.class, 0, NetworkDirection.PLAY_TO_CLIENT)
		.encoder(FaceSync::write).decoder(FaceSync::read)
		.consumerMainThread((sync, context) -> defaced.client.DefacedClient.receive(sync)).add();
	//?} else {
	private static final net.minecraftforge.network.simple.SimpleChannel CHANNEL =
		net.minecraftforge.network.NetworkRegistry.newSimpleChannel(Defaced.id("main"), () -> "1", "1"::equals, "1"::equals);

	static {
		CHANNEL.messageBuilder(FaceSync.class, 0, NetworkDirection.PLAY_TO_CLIENT)
			.encoder(FaceSync::write).decoder(FaceSync::read)
			.consumerMainThread((sync, context) -> defaced.client.DefacedClient.receive(sync)).add();
	}
	//?}

	//? if >=26 {
	public DefacedForge(FMLJavaModLoadingContext context) {
		var bus = context.getModBusGroup();
		RegisterEvent.getBus(bus).addListener(DefacedForge::register);
		EntityAttributeCreationEvent.BUS.addListener(event -> event.put(ModContent.THE_BLANK, TheBlank.attributes().build()));
		SpawnPlacementRegisterEvent.BUS.addListener(DefacedForge::placeBlanks);
		BuildCreativeModeTabContentsEvent.BUS.addListener(DefacedForge::fillTabs);
		// After other mods, so that those that protect land can say no first.
		PlayerInteractEvent.RightClickBlock.BUS.addListener(net.minecraftforge.eventbus.api.listener.Priority.LOW, DefacedForge::onUseBlock);
		PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(net.minecraftforge.eventbus.api.listener.Priority.LOW, DefacedForge::onUseEntity);
		LevelEvent.PotentialSpawns.BUS.addListener(DefacedForge::spawnBesideZombies);
		if (FMLEnvironment.dist == Dist.CLIENT) {
			DefacedForgeClient.start(bus);
		}
	}
	//?} else {
	public DefacedForge() {
		var bus = FMLJavaModLoadingContext.get().getModEventBus();
		bus.addListener(DefacedForge::register);
		bus.addListener((EntityAttributeCreationEvent event) -> event.put(ModContent.THE_BLANK, TheBlank.attributes().build()));
		bus.addListener(DefacedForge::placeBlanks);
		bus.addListener(DefacedForge::fillTabs);
		// After other mods, so that those that protect land can say no first.
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOW, DefacedForge::onUseBlock);
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOW, DefacedForge::onUseEntity);
		net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(DefacedForge::spawnBesideZombies);
		if (FMLEnvironment.dist == Dist.CLIENT) {
			DefacedForgeClient.start(bus);
		}
	}
	//?}

	@SuppressWarnings("unchecked")
	public static Packet<? super ClientGamePacketListener> packet(FaceSync sync) {
		//? if >=26 {
		// The game now has a queue for its own packets, and Forge has another one for those of mods, which can overtake them. Then this
		// would come before the mob or chunk that it is about, and get lost. In a bundle it waits in line with the game's own.
		return new net.minecraft.network.protocol.game.ClientboundBundlePacket(java.util.List.of(
			NetworkDirection.PLAY_TO_CLIENT.<ClientGamePacketListener, Object>buildPacket(CHANNEL, sync)));
		//?} elif >=1.21 {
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
		if (event.getTabKey() == ModContent.SPAWN_EGGS_TAB) {
			event.accept(ModContent.THE_BLANK_SPAWN_EGG);
		} else if (event.getTabKey() == ModContent.TOOLS_TAB) {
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
