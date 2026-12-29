package skindeep.test;

//? if fabric {
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public final class TestMod implements net.fabricmc.api.ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> Script.tickPlaying());
		ServerTickEvents.END_SERVER_TICK.register(server -> Bench.tickAll());
	}
}
//?} elif neoforge {
/*import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@net.neoforged.fml.common.Mod(value = "skindeep_test", dist = net.neoforged.api.distmarker.Dist.CLIENT)
public final class TestMod {
	public TestMod() {
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> Script.tickPlaying());
		NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> Bench.tickAll());
	}
}
*///?} elif >=26 {
/*import net.minecraftforge.event.TickEvent;

@net.minecraftforge.fml.common.Mod("skindeep_test")
public final class TestMod {
	public TestMod() {
		TickEvent.ClientTickEvent.Post.BUS.addListener(event -> Script.tickPlaying());
		TickEvent.ServerTickEvent.Post.BUS.addListener(event -> Bench.tickAll());
	}
}
*///?} else {
/*import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

@net.minecraftforge.fml.common.Mod("skindeep_test")
public final class TestMod {
	public TestMod() {
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				Script.tickPlaying();
			}
		});
		MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
			if (event.phase == TickEvent.Phase.END) {
				Bench.tickAll();
			}
		});
	}
}
*///?}
