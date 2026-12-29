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
public class TheBlankRenderer extends HumanoidMobRenderer<TheBlank, /*? if >=26 {*//*TheBlankRenderer.State, *//*?}*/TheBlankRenderer.Model> {
	private static final ResourceLocation TEXTURE = SkinDeep.id("textures/entity/the_blank.png");

	public TheBlankRenderer(EntityRendererProvider.Context context) {
		super(context, new Model(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5F);
	}

	//? if >=26 {
	/*public static class State extends net.minecraft.client.renderer.entity.state.UndeadRenderState {
		private boolean reaching;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(TheBlank blank, State state, float partialTick) {
		super.extractRenderState(blank, state, partialTick);
		state.reaching = blank.isAggressive();
	}

	@Override
	public ResourceLocation getTextureLocation(State state) {
		return TEXTURE;
	}

	public static class Model extends HumanoidModel<State> {
		Model(ModelPart root) {
			super(root);
		}

		@Override
		public void setupAnim(State state) {
			super.setupAnim(state);
			if (state.reaching) {
				AnimationUtils.animateZombieArms(leftArm, rightArm, true, state);
			}
		}
	}
	*///?} else {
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
	//?}
}
