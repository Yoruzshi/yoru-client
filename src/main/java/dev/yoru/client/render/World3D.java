package dev.yoru.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Module;
import dev.yoru.client.module.ModuleManager;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;

/** Hooks world rendering once and lets modules add translucent colored geometry (camera-relative). */
public final class World3D {
	private World3D() {}

	/** Implemented by modules that draw in the world. Coordinates are absolute world coords. */
	public interface Renderer {
		void render3D(PoseStack.Pose pose, VertexConsumer buf, float partialTick);
	}

	public static void init() {
		LevelRenderEvents.BEFORE_TRANSLUCENT_TERRAIN.register(World3D::render);
	}

	private static void render(LevelRenderContext ctx) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) return;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		camera = cam;
		PoseStack ps = ctx.poseStack();
		for (Module m : ModuleManager.MODULES) {
			if (!(m instanceof Renderer r) || !m.isEnabled()) continue;
			ps.pushPose();
			ps.translate(-cam.x, -cam.y, -cam.z);
			ctx.submitNodeCollector().submitCustomGeometry(ps, RenderTypes.debugFilledBox(), (pose, buf) -> r.render3D(pose, buf, pt));
			ps.popPose();
		}
	}

	private static Vec3 camera = Vec3.ZERO;

	/** Camera position of the frame being drawn. */
	public static Vec3 camera() { return camera; }

	/** Fade helper: 0..1 alpha factor into an ARGB color. */
	public static int fade(int argb, float f) {
		int a = (int) (((argb >>> 24) & 0xFF) * Math.max(0, Math.min(1, f)));
		return (a << 24) | (argb & 0xFFFFFF);
	}
}
