package skindeep.client;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import skindeep.Compat;
import skindeep.blank.PlayerFaceItem;

/** Draws a stolen face from its owner's skin, in the same shape as the mob faces in tools/make_models.py. */
//? if >=26 {
/*public final class PlayerFaceRenderer implements net.minecraft.client.renderer.special.SpecialModelRenderer<ResourceLocation> {
	/^* Named by assets/skindeep/items/player_face.json. ^/
	public record Unbaked() implements net.minecraft.client.renderer.special.SpecialModelRenderer.Unbaked<ResourceLocation> {
		public static final com.mojang.serialization.MapCodec<Unbaked> CODEC = com.mojang.serialization.MapCodec.unit(new Unbaked());

		@Override
		public com.mojang.serialization.MapCodec<Unbaked> type() {
			return CODEC;
		}

		@Override
		public PlayerFaceRenderer bake(net.minecraft.client.renderer.special.SpecialModelRenderer.BakingContext context) {
			return new PlayerFaceRenderer();
		}
	}

	@Override
	public ResourceLocation extractArgument(ItemStack stack) {
		return skin(stack);
	}

	@Override
	public void submit(ResourceLocation skin, PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
		collector.submitCustomGeometry(pose, net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(skin), (place, buffer) -> draw(buffer, place, light, overlay));
	}

	@Override
	public void getExtents(java.util.function.Consumer<org.joml.Vector3fc> output) {
		output.accept(new org.joml.Vector3f(0, 0, 0.45F));
		output.accept(new org.joml.Vector3f(1, 1, 0.55F));
	}

	private static ResourceLocation skin(PlayerInfo player) {
		return player.getSkin().body().texturePath();
	}

	private static ResourceLocation skin(GameProfile profile) {
		return Minecraft.getInstance().getSkinManager().createLookup(profile, false).get().body().texturePath();
	}

*///?} else {
public final class PlayerFaceRenderer {
	private PlayerFaceRenderer() {
	}

	public static void render(ItemStack stack, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {
		draw(buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(skin(stack))), pose.last(), light, overlay);
	}

	private static ResourceLocation skin(PlayerInfo player) {
		return /*? if >=1.21 {*/player.getSkin().texture()/*?} else {*//*player.getSkinLocation()*//*?}*/;
	}

	private static ResourceLocation skin(GameProfile profile) {
		return Minecraft.getInstance().getSkinManager()./*? if >=1.21 {*/getInsecureSkin(profile).texture()/*?} else {*//*getInsecureSkinLocation(profile)*//*?}*/;
	}

//?}
	private static ResourceLocation skin(ItemStack stack) {
		GameProfile owner = PlayerFaceItem.owner(stack);
		if (owner == null) {
			return DefaultPlayerSkin./*? if >=1.21 {*/getDefaultTexture()/*?} else {*//*getDefaultSkin()*//*?}*/;
		}
		ClientPacketListener connection = Minecraft.getInstance().getConnection();
		PlayerInfo online = connection == null ? null : connection.getPlayerInfo(Compat.id(owner));
		return online != null ? skin(online) : skin(owner);
	}

	private static void draw(VertexConsumer buffer, PoseStack.Pose pose, int light, int overlay) {
		slab(buffer, pose, light, overlay, 8, 8, 7.5F, 8.5F);
		// Skins have a second layer on top, for things like glasses and fringes.
		slab(buffer, pose, light, overlay, 40, 8, 7.4F, 8.6F);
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
