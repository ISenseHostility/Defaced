package skindeep.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import skindeep.ClientFaces;
import skindeep.FaceSync;
import skindeep.FaceType;
import skindeep.MobFace;
import skindeep.ModContent;
import skindeep.SkinDeep;
import skindeep.blank.Faceless;

public class SkinDeepClient implements ClientModInitializer {
	private static final ResourceLocation ICON_FRAME = ResourceLocation.withDefaultNamespace("hud/effect_background");
	private static final ResourceLocation BLANK_FACE = SkinDeep.id("textures/block/blank_block.png");

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(FaceSync.TYPE, (sync, context) -> {
			ClientLevel level = context.client().level;
			if (level == null) {
				return;
			}
			for (FaceSync.BlockFaces block : sync.blocks()) {
				ClientFaces.accept(level, block);
				// Redraws the block and those around it, as if it had changed. LevelRenderer.setBlocksDirty would do the same,
				// but Sodium's version of that leaves out the ones around it.
				BlockState state = level.getBlockState(block.pos());
				level.sendBlockUpdated(block.pos(), state, state, 0);
			}
		});
		ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> ClientFaces.forgetChunk(level, chunk.getPos()));
		// After a long teleport the game keeps the chunks it has left without saying so. When one of them is sent again, the
		// faces it has now come right after it, and any that were peeled in the meantime have to go.
		ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> ClientFaces.forgetChunk(level, chunk.getPos()));
		// Otherwise faces would turn up at the same coordinates in the next world or dimension.
		ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register((client, level) -> ClientFaces.clear());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientFaces.clear());

		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (type == EntityType.PLAYER || MobFace.of(type) != null) {
				helper.register(new BlankFaceLayer<>(renderer));
			}
		});

		EntityRendererRegistry.register(ModContent.THE_BLANK, TheBlankRenderer::new);
		BuiltinItemRendererRegistry.INSTANCE.register(ModContent.PLAYER_FACE, new PlayerFaceRenderer());
		HudRenderCallback.EVENT.register((graphics, delta) -> drawFacelessIcon(graphics));

		// Picks the Peeler model that shows the face on the blade. The numbers match tools/make_models.py.
		ItemProperties.register(ModContent.PEELER, SkinDeep.id("held_face"), (stack, level, entity, seed) -> {
			FaceType block = stack.get(ModContent.HELD_FACE);
			MobFace mob = stack.get(ModContent.HELD_MOB_FACE);
			return block != null ? (1 + block.ordinal()) / 100.0F : mob != null ? (51 + mob.ordinal()) / 100.0F : 0.0F;
		});
	}

	/** A blank face to the left of the hotbar, clear of the off hand, for as long as the player has no face. */
	private static void drawFacelessIcon(GuiGraphics graphics) {
		Minecraft client = Minecraft.getInstance();
		if (client.options.hideGui || client.player == null || !Faceless.is(client.player)) {
			return;
		}
		int x = graphics.guiWidth() / 2 - 91 - 29 - 28, y = graphics.guiHeight() - 24;
		graphics.blitSprite(ICON_FRAME, x, y, 24, 24);
		graphics.blit(BLANK_FACE, x + 4, y + 4, 0, 0, 16, 16, 16, 16);
	}
}
