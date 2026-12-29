package skindeep.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import skindeep.MobFaces;
import skindeep.SkinDeep;
import skindeep.blank.Faceless;

/** Covers the front of a peeled mob's or faceless player's head with the same blank face that peeled blocks get. */
//? if >=26 {
/*public class BlankFaceLayer<T extends net.minecraft.client.renderer.entity.state.LivingEntityRenderState, M extends EntityModel<T>> extends RenderLayer<T, M> {
*///?} else {
public class BlankFaceLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
//?}
	private static final ResourceLocation TEXTURE = SkinDeep.id("textures/block/blank_block.png");
	/** How far the blank face sticks out, in pixels. Enough to cover hoods and other outer layers. */
	private static final float THICKNESS = 0.6F;

	public BlankFaceLayer(RenderLayerParent<T, M> parent) {
		super(parent);
	}

	//? if >=26 {
	/*/^* What the game notes down about an entity before drawing it. ^/
	public interface State {
		boolean skindeep$isBlank();

		void skindeep$setBlank(boolean blank);
	}

	@Override
	public void submit(PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector, int light, T state, float headYaw, float headPitch) {
		ModelPart head = head();
		if (head == null || state.isInvisible || !((State) state).skindeep$isBlank()) {
			return;
		}
		int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
		head.visit(pose, (at, path, index, cube) -> {
			if (path.isEmpty() && index == 0) {
				collector.submitCustomGeometry(pose, net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(TEXTURE),
					(place, buffer) -> mask(buffer, place, cube, light, overlay));
			}
		});
	}

	@Nullable
	private ModelPart head() {
		if (getParentModel() instanceof HumanoidModel<?> model) {
			return model.head;
		}
		return getParentModel().root().hasChild("head") ? getParentModel().root().getChild("head") : null;
	}
	*///?} else {
	@Override
	public void render(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light, T mob, float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
		ModelPart head = head();
		if (head == null || mob.isInvisible() || !isBlank(mob)) {
			return;
		}
		VertexConsumer buffer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(TEXTURE));
		int overlay = LivingEntityRenderer.getOverlayCoords(mob, 0.0F);
		pose.pushPose();
		if (getParentModel() instanceof HumanoidModel<?> model && model.young) {
			// Baby zombies have bigger heads for their size. This is how vanilla draws them.
			pose.scale(0.75F, 0.75F, 0.75F);
			pose.translate(0.0F, 1.0F, 0.0F);
		}
		head.visit(pose, (at, path, index, cube) -> {
			if (path.isEmpty() && index == 0) {
				mask(buffer, at, cube, light, overlay);
			}
		});
		pose.popPose();
	}

	@Nullable
	private ModelPart head() {
		if (getParentModel() instanceof HumanoidModel<?> model) {
			return model.head;
		}
		return getParentModel() instanceof net.minecraft.client.model.HierarchicalModel<?> model ? model.root().getChild("head") : null;
	}
	//?}

	public static boolean isBlank(LivingEntity entity) {
		return entity instanceof Player player ? Faceless.is(player) : MobFaces.lost(entity) != null;
	}

	private static void mask(VertexConsumer buffer, PoseStack.Pose pose, ModelPart.Cube head, int light, int overlay) {
		float x0 = head.minX, x1 = head.maxX, y0 = head.minY, y1 = head.maxY, back = head.minZ, front = back - THICKNESS;
		float rim = 1 / 16.0F;
		// Models are upside down: minY is the top. Corners go top left, bottom left, bottom right, top right.
		FaceQuads.quad(buffer, pose, light, overlay, 0, 0, -1, 0, 0, 1, 1, x1, y0, front, x1, y1, front, x0, y1, front, x0, y0, front);
		FaceQuads.quad(buffer, pose, light, overlay, 1, 0, 0, 0, 0, rim, 1, x1, y0, back, x1, y1, back, x1, y1, front, x1, y0, front);
		FaceQuads.quad(buffer, pose, light, overlay, -1, 0, 0, 0, 0, rim, 1, x0, y0, front, x0, y1, front, x0, y1, back, x0, y0, back);
		FaceQuads.quad(buffer, pose, light, overlay, 0, -1, 0, 0, 0, 1, rim, x1, y0, back, x1, y0, front, x0, y0, front, x0, y0, back);
		FaceQuads.quad(buffer, pose, light, overlay, 0, 1, 0, 0, 0, 1, rim, x1, y1, front, x1, y1, back, x0, y1, back, x0, y1, front);
	}
}
