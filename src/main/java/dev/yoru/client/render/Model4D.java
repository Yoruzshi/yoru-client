package dev.yoru.client.render;

import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.YoruClient;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * A "4D" skin: extra textured cuboids that ride on the player's model parts (0 head, 1 body, 2 right arm, 3 left arm, 4 right leg,
 * 5 left leg). Loaded from assets/yoru/models4d/&lt;name&gt;.json with a 64x64 texture; each cuboid uses the usual box UV layout.
 */
public final class Model4D {
	private record Cube(int p, int u, int v, int w, int h, int d, float x, float y, float z, float rx, float ry, float rz) {}

	private static final Map<String, Model4D> CACHE = new HashMap<>();
	public final Identifier texture;
	private final List<Cube> cubes = new ArrayList<>();

	private Model4D(String name, JsonObject o) {
		texture = Identifier.fromNamespaceAndPath(YoruClient.ID, "textures/skins/" + o.get("texture").getAsString() + ".png");
		for (JsonElement e : o.getAsJsonArray("cuboids")) {
			JsonObject c = e.getAsJsonObject();
			cubes.add(new Cube(c.get("p").getAsInt(), c.get("u").getAsInt(), c.get("v").getAsInt(), c.get("w").getAsInt(), c.get("h").getAsInt(), c.get("d").getAsInt(),
					c.get("x").getAsFloat(), c.get("y").getAsFloat(), c.get("z").getAsFloat(), c.get("rx").getAsFloat(), c.get("ry").getAsFloat(), c.get("rz").getAsFloat()));
		}
	}

	/** Null when the character has no 4D file. */
	public static synchronized Model4D load(String name) {
		if (CACHE.containsKey(name)) return CACHE.get(name);
		Model4D m = null;
		try (var in = Model4D.class.getResourceAsStream("/assets/yoru/models4d/" + name + ".json")) {
			if (in != null) m = new Model4D(name, JsonParser.parseReader(new InputStreamReader(in)).getAsJsonObject());
		} catch (Exception e) { YoruClient.LOG.warn("4D model {} failed: {}", name, e.toString()); }
		CACHE.put(name, m);
		return m;
	}

	private static final Map<Identifier, Object> TYPES = new HashMap<>();

	/**
	 * A textured entity render type for the texture, found by reflection because RenderTypes' names move between versions;
	 * null (and one log line listing what exists) when none matches. T is inferred as whatever the caller needs.
	 */
	@SuppressWarnings("unchecked")
	public static synchronized <T> T renderType(Identifier tex) {
		if (TYPES.containsKey(tex)) return (T) TYPES.get(tex);
		Object found = null;
		var all = net.minecraft.client.renderer.rendertype.RenderTypes.class.getMethods();
		try {
			outer:
			for (String n : new String[] {"entityCutoutNoCull", "entityCutout", "entityNoOutline", "entitySolid", "entityTranslucent"})
				for (var m : all)
					if (m.getName().equals(n) && m.getParameterCount() == 1 && m.getParameterTypes()[0] == Identifier.class) { found = m.invoke(null, tex); break outer; }
		} catch (Exception e) { YoruClient.LOG.warn("4D render type failed: {}", e.toString()); }
		if (found == null) {
			StringBuilder sb = new StringBuilder();
			for (var m : all) if (m.getName().toLowerCase().contains("entity")) sb.append(m.getName()).append(java.util.Arrays.toString(m.getParameterTypes()).replace("class ", "")).append(' ');
			YoruClient.LOG.warn("4D: no textured render type found; RenderTypes has: {}", sb);
		}
		TYPES.put(tex, found);
		return (T) found;
	}

	public boolean has(int part) { for (Cube c : cubes) if (c.p == part) return true; return false; }

	public void emit(int part, PoseStack.Pose pose, VertexConsumer b, int light) {
		for (Cube c : cubes) if (c.p == part) cube(c, pose, b, light);
	}

	private static void cube(Cube c, PoseStack.Pose pose, VertexConsumer b, int light) {
		float x0 = c.x, y0 = c.y, z0 = c.z, x1 = x0 + c.w, y1 = y0 + c.h, z1 = z0 + c.d, px = x0 + c.w / 2f, pz = z0 + c.d / 2f;
		float[] cs = {x0, x1}, zs = {z0, z1};
		// face: 4 corners (x index, y 0/1, z index) with their texel offsets, then the outward normal
		float u = c.u, v = c.v, w = c.w, h = c.h, d = c.d;
		quad(pose, b, light, c, px, y0, pz, new float[][] {{x0, y0, z0, u + d, v + d}, {x1, y0, z0, u + d + w, v + d}, {x1, y1, z0, u + d + w, v + d + h}, {x0, y1, z0, u + d, v + d + h}}, 0, 0, -1);           // front
		quad(pose, b, light, c, px, y0, pz, new float[][] {{x1, y0, z1, u + 2 * d + w, v + d}, {x0, y0, z1, u + 2 * d + 2 * w, v + d}, {x0, y1, z1, u + 2 * d + 2 * w, v + d + h}, {x1, y1, z1, u + 2 * d + w, v + d + h}}, 0, 0, 1); // back
		quad(pose, b, light, c, px, y0, pz, new float[][] {{x0, y0, z1, u, v + d}, {x0, y0, z0, u + d, v + d}, {x0, y1, z0, u + d, v + d + h}, {x0, y1, z1, u, v + d + h}}, -1, 0, 0);                           // right (x-)
		quad(pose, b, light, c, px, y0, pz, new float[][] {{x1, y0, z0, u + d + w, v + d}, {x1, y0, z1, u + 2 * d + w, v + d}, {x1, y1, z1, u + 2 * d + w, v + d + h}, {x1, y1, z0, u + d + w, v + d + h}}, 1, 0, 0); // left (x+)
		quad(pose, b, light, c, px, y0, pz, new float[][] {{x0, y0, z1, u + d, v}, {x1, y0, z1, u + d + w, v}, {x1, y0, z0, u + d + w, v + d}, {x0, y0, z0, u + d, v + d}}, 0, -1, 0);                         // top
		quad(pose, b, light, c, px, y0, pz, new float[][] {{x0, y1, z0, u + d + w, v}, {x1, y1, z0, u + d + 2 * w, v}, {x1, y1, z1, u + d + 2 * w, v + d}, {x0, y1, z1, u + d + w, v + d}}, 0, 1, 0);       // bottom
	}

	private static void quad(PoseStack.Pose pose, VertexConsumer b, int light, Cube c, float pvx, float pvy, float pvz, float[][] q, float nx, float ny, float nz) {
		float[] n = rot(nx, ny, nz, c);
		for (float[] p : q) {
			float[] r = rot(p[0] - pvx, p[1] - pvy, p[2] - pvz, c);
			b.addVertex(pose, (pvx + r[0]) / 16f, (pvy + r[1]) / 16f, (pvz + r[2]) / 16f).setColor(0xFFFFFFFF).setUv(p[3] / 64f, p[4] / 64f)
					.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, n[0], n[1], n[2]);
		}
	}

	/** Rotates a vector by the cuboid's rz, then ry, then rx (degrees). */
	private static float[] rot(float x, float y, float z, Cube c) {
		double a = Math.toRadians(c.rz), cs = Math.cos(a), sn = Math.sin(a);
		double x1 = x * cs - y * sn, y1 = x * sn + y * cs;
		a = Math.toRadians(c.ry); cs = Math.cos(a); sn = Math.sin(a);
		double x2 = x1 * cs + z * sn, z2 = -x1 * sn + z * cs;
		a = Math.toRadians(c.rx); cs = Math.cos(a); sn = Math.sin(a);
		double y3 = y1 * cs - z2 * sn, z3 = y1 * sn + z2 * cs;
		return new float[] {(float) x2, (float) y3, (float) z3};
	}
}
