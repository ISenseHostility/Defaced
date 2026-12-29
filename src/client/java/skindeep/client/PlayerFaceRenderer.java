package skindeep.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;

/** Draws a stolen face from its owner's skin, in the same shape as the mob faces in tools/make_models.py. */
public class PlayerFaceRenderer implements BuiltinItemRendererRegistry.DynamicItemRenderer {
	@Override
	public void render(ItemStack stack, ItemDisplayContext mode, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(skin(stack.get(DataComponents.PROFILE)).texture()));
		slab(buffer, pose.last(), light, overlay, 8, 8, 7.5F, 8.5F);
		// Skins have a second layer on top, for things like glasses and fringes.
		slab(buffer, pose.last(), light, overlay, 40, 8, 7.4F, 8.6F);
	}

	private static PlayerSkin skin(ResolvableProfile owner) {
		GameProfile profile = owner == null ? new GameProfile(Util.NIL_UUID, "") : owner.gameProfile();
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		PlayerInfo online = connection == null ? null : connection.getPlayerInfo(profile.getId());
		if (online != null) {
			return online.getSkin();
		}
		return profile.getProperties().isEmpty() ? DefaultPlayerSkin.get(profile) : Minecraft.getInstance().getSkinManager().getInsecureSkin(profile);
	}

	/** An upright 16 pixel panel showing 8 pixels of the skin on both sides, with its edge pixels wrapped round the rim. */
	private static void slab(VertexConsumer buffer, PoseStack.Pose pose, int light, int overlay, float u, float v, float back, float front) {
		float u0 = u / 64, v0 = v / 64, u1 = (u + 8) / 64, v1 = (v + 8) / 64, edge = 0.5F / 64;
		FaceQuads.quad(buffer, pose, light, overlay, 0, 0, 1, u0, v0, u1, v1, 0, 16, front, 0, 0, front, 16, 0, front, 16, 16, front);
		FaceQuads.quad(buffer, pose, light, overlay, 0, 0, -1, u0, v0, u1, v1, 16, 16, back, 16, 0, back, 0, 0, back, 0, 16, back);
		FaceQuads.quad(buffer, pose, light, overlay, 0, 1, 0, u0, v0, u1, v0 + edge, 0, 16, back, 0, 16, front, 16, 16, front, 16, 16, back);
		FaceQuads.quad(buffer, pose, light, overlay, 0, -1, 0, u0, v1 - edge, u1, v1, 0, 0, front, 0, 0, back, 16, 0, back, 16, 0, front);
		FaceQuads.quad(buffer, pose, light, overlay, -1, 0, 0, u0, v0, u0 + edge, v1, 0, 16, back, 0, 0, back, 0, 0, front, 0, 16, front);
		FaceQuads.quad(buffer, pose, light, overlay, 1, 0, 0, u1 - edge, v0, u1, v1, 16, 16, front, 16, 0, front, 16, 0, back, 16, 16, back);
	}
}
