//? if neoforge {
/*package defaced.loader.neoforge;

import defaced.Defaced;
import defaced.FaceInteractions;
import defaced.FaceSync;
import defaced.ModContent;
import defaced.blank.TheBlank;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Defaced.MOD_ID)
public final class DefacedNeoForge {
	public DefacedNeoForge(IEventBus bus, Dist side) {
		bus.addListener(DefacedNeoForge::register);
		bus.addListener(DefacedNeoForge::registerPackets);
		bus.addListener(DefacedNeoForge::fillTabs);
		bus.addListener((EntityAttributeCreationEvent event) -> event.put(ModContent.THE_BLANK, TheBlank.attributes().build()));
		bus.addListener((RegisterSpawnPlacementsEvent event) -> event.register(ModContent.THE_BLANK, TheBlank.PLACEMENT,
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
		// After other mods, so that those that protect land can say no first.
		NeoForge.EVENT_BUS.addListener(EventPriority.LOW, DefacedNeoForge::onUseBlock);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOW, DefacedNeoForge::onUseEntity);
		if (side == Dist.CLIENT) {
			DefacedNeoForgeClient.start(bus);
		}
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void register(RegisterEvent event) {
		ResourceKey key = event.getRegistryKey();
		ModContent.forEach(key, (id, thing) -> event.register(key, id, () -> thing));
		event.register(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, Defaced.id("beside_zombies"), () -> BesideZombies.CODEC);
	}

	private static void registerPackets(RegisterPayloadHandlersEvent event) {
		//? if >=26 {
		event.registrar("1").playToClient(FaceSync.TYPE, FaceSync.STREAM_CODEC);
		//?} else {
		event.registrar("1").playToClient(FaceSync.TYPE, FaceSync.STREAM_CODEC, (sync, context) -> defaced.client.DefacedClient.receive(sync));
		//?}
	}

	private static void fillTabs(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == ModContent.SPAWN_EGGS_TAB) {
			event.accept(ModContent.THE_BLANK_SPAWN_EGG);
		} else if (event.getTabKey() == ModContent.TOOLS_TAB) {
			ModContent.tools().forEach(event::accept);
		}
	}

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
}
*///?}
