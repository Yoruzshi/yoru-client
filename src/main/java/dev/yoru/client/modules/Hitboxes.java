package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.render.World3D;

/** Thin wireframe boxes on every entity's real hitbox, like vanilla's F3+B but without the debug screen. */
public class Hitboxes extends Module implements World3D.Renderer {
	private final Setting.Color color = add(new Setting.Color("Color", 0.33f, true));
	private final Setting.Num width = add(new Setting.Num("Width", 0.015, 0.005, 0.05, 0.005));

	public Hitboxes() { super("Hitboxes", "Draws every entity's real hitbox, like vanilla's F3+B without the debug overlay.", Category.VISUALS, false); }

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		if (mc.level == null) return;
		int col = 0xFF000000 | (color.rgb(255, 0) & 0xFFFFFF);
		boolean free = Freecam.detached();
		for (var e : mc.level.entitiesForRendering()) {
			if (e == mc.player && (free || mc.options.getCameraType().isFirstPerson())) continue;
			if (free && e == mc.getCameraEntity()) continue;
			Draw3D.edges(pose, buf, e.getBoundingBox(), width.value, col);
		}
	}
}
