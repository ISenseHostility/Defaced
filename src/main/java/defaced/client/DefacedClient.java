package defaced.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import defaced.ClientFaces;
import defaced.FaceOwner;
import defaced.FaceSync;
import defaced.HeldFace;
import defaced.FaceType;
import defaced.MobFace;
import defaced.ModContent;
import defaced.Defaced;
import defaced.blank.Faceless;

/** The client's side of what every loader shares. */
public final class DefacedClient {
	private static final ResourceLocation BLANK_FACE = Defaced.id("textures/block/blank_block.png");

	private DefacedClient() {
	}

	//? if <26 {
	/** Picks the Peeler model that shows the face on the blade. The numbers match tools/make_models.py. */
	public static void registerItemProperties() {
		net.minecraft.client.renderer.item.ItemProperties.register(ModContent.PEELER, Defaced.id("held_face"), (stack, level, entity, seed) -> {
			FaceType block = HeldFace.block(stack);
			MobFace mob = HeldFace.mob(stack);
			return block != null ? (1 + block.ordinal()) / 100.0F : mob != null ? (51 + mob.ordinal()) / 100.0F : 0.0F;
		});
	}
	//?}

	/** Has to be called on the game's main thread, in the order that the server sent them. */
	public static void receive(FaceSync sync) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return;
		}
		List<BlockPos> glowing = new ArrayList<>();
		for (FaceSync.BlockFaces block : sync.blocks()) {
			if (ClientFaces.accept(level, block)) {
				glowing.add(block.pos());
			}
			// Redraws the block and those around it, as if it had changed. LevelRenderer.setBlocksDirty would do the same,
			// but Sodium's version of that leaves out the ones around it.
			BlockState state = level.getBlockState(block.pos());
			level.sendBlockUpdated(block.pos(), state, state, 0);
		}
		if (!glowing.isEmpty()) {
			// Faces come right after their chunk, but the light that was sent with that chunk has to wait in line. It takes the
			// place of anything that was worked out before, so this has to be done again once that light is in.
			level.queueLightUpdate(() -> {
				level.getLightEngine().runLightUpdates();
				for (BlockPos pos : glowing) {
					for (Direction side : Direction.values()) {
						level.getLightEngine().checkBlock(pos.relative(side));
					}
				}
			});
		}
		for (FaceSync.OwnFace face : sync.entities()) {
			if (level.getEntity(face.entity()) instanceof FaceOwner owner) {
				owner.defaced$set(face.lost(), face.faceless());
			}
		}
	}

	/** A blank face to the left of the hotbar, clear of the off hand, for as long as the player has no face. */
	public static void drawFacelessIcon(GuiGraphics graphics) {
		Minecraft client = Minecraft.getInstance();
		if (client./*? if >=26.4 {*//*gui.hud.isHidden()*//*?} else {*/options.hideGui/*?}*/ || client.player == null || !Faceless.is(client.player)) {
			return;
		}
		int x = graphics.guiWidth() / 2 - 91 - 29 - 28, y = graphics.guiHeight() - 24;
		//? if >=26 {
		/*var pipeline = net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED;
		graphics.blitSprite(pipeline, ResourceLocation.withDefaultNamespace("hud/effect_background"), x, y, 24, 24);
		graphics.blit(pipeline, BLANK_FACE, x + 4, y + 4, 0, 0, 16, 16, 16, 16);
		*///?} elif >=1.21 {
		graphics.blitSprite(ResourceLocation.withDefaultNamespace("hud/effect_background"), x, y, 24, 24);
		graphics.blit(BLANK_FACE, x + 4, y + 4, 0, 0, 16, 16, 16, 16);
		//?} else {
		/*graphics.blit(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.INVENTORY_LOCATION, x, y, 141, 166, 24, 24);
		graphics.blit(BLANK_FACE, x + 4, y + 4, 0, 0, 16, 16, 16, 16);
		*///?}
	}
}
