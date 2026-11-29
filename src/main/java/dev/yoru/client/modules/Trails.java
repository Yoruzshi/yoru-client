package dev.yoru.client.modules;

import java.util.ArrayDeque;
import java.util.Iterator;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.render.World3D;
import net.minecraft.world.phys.Vec3;

/** Fading ribbon that follows your path. */
public class Trails extends Module implements World3D.Renderer {
	private final Setting.Color color = add(new Setting.Color("Color", 0.75f, true));
	private final Setting.Num length = add(new Setting.Num("Length", 20, 4, 60, 1));
	private final Setting.Num height = add(new Setting.Num("Height", 0.5, 0.05, 1.8, 0.05));
	private final Setting.Num offset = add(new Setting.Num("Offset Y", 0.1, 0, 1.8, 0.05));
	private final Setting.Bool firstPerson = add(new Setting.Bool("Show in first person", false));

	private final ArrayDeque<Vec3> points = new ArrayDeque<>();

	public Trails() { super("Trails", "A glowing ribbon behind you while you move.", Category.VISUALS, false); }

	@Override
	public void onTick() {
		if (mc.player == null) return;
		Vec3 p = mc.player.position();
		if (points.isEmpty() || points.peekFirst().distanceToSqr(p) > 0.0004) points.addFirst(p);
		else if (!points.isEmpty()) points.removeLast(); // standing still: shrink
		while (points.size() > length.i()) points.removeLast();
	}

	@Override
	public void onDisable() { points.clear(); }

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		if (mc.player == null || points.size() < 2) return;
		if (!firstPerson.value && mc.options.getCameraType().isFirstPerson()) return;
		Vec3 prev = mc.player.getPosition(pt);
		int n = points.size(), i = 0;
		double y0 = offset.value, y1 = offset.value + height.value;
		Iterator<Vec3> it = points.iterator();
		while (it.hasNext()) {
			Vec3 cur = it.next();
			int a = World3D.fade(color.rgb(200, i * 0.03f), 1 - i / (float) n);
			int b = World3D.fade(color.rgb(200, (i + 1) * 0.03f), 1 - (i + 1) / (float) n);
			Draw3D.quad(pose, buf, prev.x, prev.y + y0, prev.z, a & 0x00FFFFFF | ((a >>> 25) << 24), cur.x, cur.y + y0, cur.z, b & 0x00FFFFFF | ((b >>> 25) << 24),
					cur.x, cur.y + y1, cur.z, b, prev.x, prev.y + y1, prev.z, a);
			prev = cur;
			i++;
		}
	}
}
