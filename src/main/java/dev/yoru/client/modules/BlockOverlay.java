package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.render.Esp2D;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Custom highlight for the block you look at: fill + outline, color/RGB, animations. */
public class BlockOverlay extends Module implements Esp2D.Overlay {
	private final Setting.Color color = add(new Setting.Color("Color", 0.92f, false));
	private final Setting.Num fill = add(new Setting.Num("Fill", 0.22, 0, 1, 0.02));
	private final Setting.Bool outline = add(new Setting.Bool("Outline", true));
	private final Setting.Num width = add(new Setting.Num("Outline width", 0.008, 0.002, 0.03, 0.001));
	private final Setting.Mode anim = add(new Setting.Mode("Animation", 1, "None", "Pulse", "Breathe", "Grow", "Heartbeat", "Flow", "Strobe", "Corner Pulse", "Shake", "Fade"));
	private final Setting.Mode outlineShape = add(new Setting.Mode("Outline Style", 0, "Full", "Corners"));
	private final Setting.Num speed = add(new Setting.Num("Speed", 1, 0.2, 4, 0.1));
	private final Setting.Bool through = add(new Setting.Bool("Render through blocks", false));
	private final Setting.Num throughWidth = add(new Setting.Num("Through width", 2, 1, 4, 1));
	private final Setting.Bool hideVanilla = add(new Setting.Bool("Hide vanilla outline", true));
	private final Setting.Bool smooth = add(new Setting.Bool("Smooth move", true));
	private final Setting.Num smoothSpeed = add(new Setting.Num("Smooth speed", 14, 2, 40, 1));

	// last box/color the 3D hook produced; the screen overlay draws it through walls
	private AABB throughBox;
	private int throughColor;
	private long throughNs;
	private AABB shown;
	private long lastFrame;

	private BlockPos last;
	private long since;

	public BlockOverlay() {
		super("Block Overlay", "The block you aim at lights up with your color: soft fill, clean outline and a smooth glide when you look around.", Category.VISUALS, false);
		LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((ctx, state) -> {
			if (!isEnabled() || mc.level == null) return true;
			BlockPos pos = state.pos();
			if (!pos.equals(last)) { last = pos.immutable(); since = System.currentTimeMillis(); }
			VoxelShape shape = mc.level.getBlockState(pos).getShape(mc.level, pos);
			AABB box = (shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds()).move(pos);

			double t = System.currentTimeMillis() / 1000.0 * speed.value;
			float pulse = switch (anim.get()) {
				case "Pulse", "Corner Pulse" -> (float) (0.55 + 0.45 * Math.sin(t * 4));
				case "Breathe" -> (float) (0.3 + 0.7 * (Math.sin(t * 1.5) * 0.5 + 0.5));
				case "Heartbeat" -> { double hb = t * 2.2 % 1; yield (float) (hb < 0.12 ? 1 : hb < 0.22 ? 0.4 : hb < 0.3 ? 1 : 0.25); }
				case "Strobe" -> ((long) (t * 6) % 2 == 0) ? 1f : 0.15f;
				case "Fade" -> (float) Math.min(1.0, (System.currentTimeMillis() - since) / (300 / speed.value));
				default -> 1f;
			};
			double grow = anim.is("Grow") ? Math.min(1, (System.currentTimeMillis() - since) / (250 / speed.value)) : 1;
			Vec3 c = box.getCenter();
			// shortcut: shake just jitters the box inflate rather than true per-axis noise, cheap and reads fine at these magnitudes
			double inflate = 0.002 + (anim.is("Shake") ? 0.01 * Math.sin(t * 25) : 0);
			box = new AABB(c.x - (box.getXsize() / 2 + inflate) * grow, c.y - (box.getYsize() / 2 + inflate) * grow, c.z - (box.getZsize() / 2 + inflate) * grow,
					c.x + (box.getXsize() / 2 + inflate) * grow, c.y + (box.getYsize() / 2 + inflate) * grow, c.z + (box.getZsize() / 2 + inflate) * grow);

			// glide from the last block to the new one
			long now = System.nanoTime();
			float dt = lastFrame == 0 ? 1 : Math.min(0.1f, (now - lastFrame) / 1e9f);
			lastFrame = now;
			if (smooth.value && shown != null && shown.getCenter().distanceToSqr(box.getCenter()) < 64) {
				double k = 1 - Math.exp(-smoothSpeed.value * dt);
				shown = new AABB(shown.minX + (box.minX - shown.minX) * k, shown.minY + (box.minY - shown.minY) * k, shown.minZ + (box.minZ - shown.minZ) * k,
						shown.maxX + (box.maxX - shown.maxX) * k, shown.maxY + (box.maxY - shown.maxY) * k, shown.maxZ + (box.maxZ - shown.maxZ) * k);
				box = shown;
			} else shown = box;

			Vec3 cam = ctx.levelState().cameraRenderState.pos;
			int fillC, lineC;
			if (anim.is("Flow")) {
				// cycles the outline's own hue over time, independent of the color picker's rainbow toggle
				float h = (color.hue + (float) (t * 0.15)) % 1f;
				int base = java.awt.Color.HSBtoRGB(h, color.sat, 1f) & 0xFFFFFF;
				fillC = ((int) (fill.value * 255) << 24) | base;
				lineC = (230 << 24) | base;
			} else {
				fillC = color.rgb((int) (fill.value * 255 * pulse), 0);
				lineC = color.rgb((int) (230 * Math.max(0.4f, pulse)), 0.1f);
			}
			if (through.value && System.nanoTime() % 20 == 0) System.out.println("[yoru-bo] hook through box=" + box); // TEMP diag
			throughBox = box; throughColor = lineC; throughNs = System.nanoTime();
			boolean corners = outlineShape.is("Corners") || anim.is("Corner Pulse");
			AABB fb = box;
			var ps = ctx.poseStack();
			ps.pushPose();
			ps.translate(-cam.x, -cam.y, -cam.z);
			ctx.submitNodeCollector().submitCustomGeometry(ps, RenderTypes.debugFilledBox(), (pose, buf) -> {
				if (fill.value > 0) Draw3D.box(pose, buf, fb, fillC);
				if (outline.value && !through.value) {
					if (corners) Draw3D.corners(pose, buf, fb, width.value, 0.22, lineC);
					else Draw3D.edges(pose, buf, fb, width.value, lineC);
				}
			});
			ps.popPose();
			return !hideVanilla.value;
		});
	}

	/** shortcut: through-walls mode draws the full 12-edge outline (no Corners style) as a screen overlay; the fill stays depth-tested. */
	@Override
	public void draw2D(GuiGraphicsExtractor g) {
		if (through.value) System.out.println("[yoru-bo] draw2D box=" + throughBox + " age=" + (System.nanoTime() - throughNs) / 1000000); // TEMP diag
		if (!through.value || !outline.value || throughBox == null || System.nanoTime() - throughNs > 150_000_000L) return;
		Esp2D.box(g, throughBox, throughColor, throughWidth.i());
	}

}
