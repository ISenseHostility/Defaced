package skindeep.client;

import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import skindeep.SkinDeep;
import skindeep.blank.TheBlank;

/** Stands and walks like a player, and reaches out when it is after someone. A stolen face is drawn by vanilla's head item layer. */
public class TheBlankRenderer extends HumanoidMobRenderer<TheBlank, TheBlankRenderer.Model> {
	private static final ResourceLocation TEXTURE = SkinDeep.id("textures/entity/the_blank.png");

	public TheBlankRenderer(EntityRendererProvider.Context context) {
		super(context, new Model(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5F);
	}

	@Override
	public ResourceLocation getTextureLocation(TheBlank blank) {
		return TEXTURE;
	}

	public static class Model extends HumanoidModel<TheBlank> {
		Model(ModelPart root) {
			super(root);
		}

		@Override
		public void setupAnim(TheBlank blank, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
			super.setupAnim(blank, limbSwing, limbSwingAmount, age, headYaw, headPitch);
			if (blank.isAggressive()) {
				AnimationUtils.animateZombieArms(leftArm, rightArm, true, attackTime, age);
			}
		}
	}
}
