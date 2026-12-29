package skindeep.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

final class FaceQuads {
	private FaceQuads() {
	}

	/** Draws a rectangle. Corners are x, y, z in pixels and go top left, bottom left, bottom right, top right. */
	static void quad(VertexConsumer buffer, PoseStack.Pose pose, int light, int overlay, float nx, float ny, float nz, float u0, float v0, float u1, float v1, float... corners) {
		for (int i = 0; i < 4; i++) {
			float x = corners[i * 3] / 16.0F, y = corners[i * 3 + 1] / 16.0F, z = corners[i * 3 + 2] / 16.0F;
			float u = i < 2 ? u0 : u1, v = i == 0 || i == 3 ? v0 : v1;
			//? if >=1.21 {
			buffer.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
			//?} else {
			/*buffer.vertex(pose.pose(), x, y, z).color(-1).uv(u, v).overlayCoords(overlay).uv2(light).normal(pose.normal(), nx, ny, nz).endVertex();
			*///?}
		}
	}
}
