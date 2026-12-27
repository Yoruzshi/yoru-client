package dev.yoru.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.Profiler;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.ModuleManager;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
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
		// 26.4 split the single render-pass context into extract/collect-submits stages; this is where custom
		// submitted geometry for a frame is gathered now, replacing the old BEFORE_TRANSLUCENT_TERRAIN hook.
		LevelRenderEvents.COLLECT_SUBMITS.register(World3D::render);
	}

	private static void render(LevelSubmitContext ctx) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) return;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 cam = ctx.levelState().cameraRenderState.pos;
		camera = cam;
		captureMatrices(ctx.levelState().cameraRenderState);
		PoseStack ps = ctx.poseStack();
		for (Module m : ModuleManager.MODULES) {
			if (!(m instanceof Renderer r) || !m.isEnabled()) continue;
			ps.pushPose();
			ps.translate(-cam.x, -cam.y, -cam.z);
			ctx.submitNodeCollector().submitCustomGeometry(ps, RenderTypes.debugFilledBox(), (pose, buf) -> { long t0 = Profiler.t(); r.render3D(pose, buf, pt); Profiler.add(m, t0); });
			ps.popPose();
		}
	}

	private static Vec3 camera = Vec3.ZERO;

	// The camera's real projection and view-rotation matrices of the frame being drawn (FOV changer, sprint FOV, aspect and all).
	// The 2D ESP overlay projects with these so its boxes sit exactly on the blocks. They are found by type/name once,
	// because the render-state class changes between Minecraft versions; if nothing matches, Esp2D falls back to its own math.
	private static final org.joml.Matrix4f PROJ = new org.joml.Matrix4f(), VIEW = new org.joml.Matrix4f();
	private static java.lang.reflect.Field fProj, fView;
	private static boolean scanned, haveMatrices;

	private static void captureMatrices(Object state) {
		try {
			if (!scanned) {
				scanned = true;
				for (var f : state.getClass().getDeclaredFields()) {
					if (!org.joml.Matrix4fc.class.isAssignableFrom(f.getType())) continue;
					String n = f.getName().toLowerCase(java.util.Locale.ROOT);
					dev.yoru.client.YoruClient.LOG.info("[esp] camera render state matrix field: {}", f.getName());
					f.setAccessible(true);
					if (n.contains("proj")) fProj = f; else if (n.contains("view") || n.contains("rot")) fView = f;
				}
			}
			if (fProj == null || fView == null) return;
			PROJ.set((org.joml.Matrix4fc) fProj.get(state));
			VIEW.set((org.joml.Matrix4fc) fView.get(state));
			haveMatrices = true;
		} catch (Exception e) {
			haveMatrices = false;
			fProj = fView = null;
		}
	}

	public static boolean hasMatrices() { return haveMatrices; }

	/** Clip-space position (x, y, z, w) of a world point with the real camera; w <= 0 means behind the camera. */
	public static org.joml.Vector4f clip(double x, double y, double z) {
		var v = new org.joml.Vector4f((float) (x - camera.x), (float) (y - camera.y), (float) (z - camera.z), 1f);
		VIEW.transform(v);
		PROJ.transform(v);
		return v;
	}

	/** Camera position of the frame being drawn. */
	public static Vec3 camera() { return camera; }

	/** Fade helper: 0..1 alpha factor into an ARGB color. */
	public static int fade(int argb, float f) {
		int a = (int) (((argb >>> 24) & 0xFF) * Math.max(0, Math.min(1, f)));
		return (a << 24) | (argb & 0xFFFFFF);
	}
}
