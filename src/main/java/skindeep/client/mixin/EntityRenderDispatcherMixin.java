package skindeep.client.mixin;

import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import skindeep.MobFace;
import skindeep.client.BlankFaceLayer;

/** Lets everyone who can lose their face be drawn without one. */
@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
	@Shadow
	private Map<EntityType<?>, EntityRenderer<?/*? if >=26 {*//*, ?*//*?}*/>> renderers;
	@Shadow
	private Map<?, EntityRenderer<?/*? if >=26 {*//*, ?*//*?}*/>> playerRenderers;

	@Inject(method = "onResourceManagerReload", at = @At("TAIL"))
	private void skindeep$addLayers(CallbackInfo ci) {
		renderers.forEach((type, renderer) -> {
			if (MobFace.of(type) != null) {
				skindeep$addLayer(renderer);
			}
		});
		playerRenderers.values().forEach(EntityRenderDispatcherMixin::skindeep$addLayer);
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void skindeep$addLayer(Object renderer) {
		if (renderer instanceof LivingEntityRenderer living) {
			((LivingEntityRendererAccessor) living).skindeep$layers().add(new BlankFaceLayer(living));
		}
	}
}
