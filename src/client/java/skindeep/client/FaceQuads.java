package skindeep.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

final class FaceQuads {
	private FaceQuads() {
	}

	/** Draws a rectangle. Corners are x, y, z in pixels and go top left, bottom left, bottom right, top right. */
	static void quad(VertexConsumer buffer, PoseStack.Pose pose, int light, int overlay, float nx, float ny, float nz, float u0, float v0, float u1, float v1, float... corners) {
		for (int i = 0; i < 4; i++) {
			buffer.addVertex(pose, corners[i * 3] / 16.0F, corners[i * 3 + 1] / 16.0F, corners[i * 3 + 2] / 16.0F)
				.setColor(-1)
				.setUv(i < 2 ? u0 : u1, i == 0 || i == 3 ? v0 : v1)
				.setOverlay(overlay)
				.setLight(light)
				.setNormal(pose, nx, ny, nz);
		}
	}
}
