package dev.yoru.client.modules;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Tiny software renderer for cuboid item models (Blockbench swords): draws the model the way the inventory would, for the picker tiles. */
final class ModelThumb {
	private ModelThumb() {}

	private record Face(double[][] p, double[][] uv, BufferedImage img, double shade) {}

	/** Parses lenient pack JSON (Blockbench leaves trailing commas). */
	static JsonObject parse(String text) {
		return JsonParser.parseString(text.replaceAll(",(\\s*[}\\]])", "$1")).getAsJsonObject();
	}

	private static double[] rot(double[] v, double rx, double ry, double rz) {
		double x = v[0], y = v[1], z = v[2], c = Math.cos(Math.toRadians(rx)), s = Math.sin(Math.toRadians(rx));
		double y1 = y * c - z * s, z1 = y * s + z * c; y = y1; z = z1;
		c = Math.cos(Math.toRadians(ry)); s = Math.sin(Math.toRadians(ry));
		double x1 = x * c + z * s; z1 = -x * s + z * c; x = x1; z = z1;
		c = Math.cos(Math.toRadians(rz)); s = Math.sin(Math.toRadians(rz));
		x1 = x * c - y * s; y1 = x * s + y * c;
		return new double[]{x1, y1, z};
	}

	private static double[] arr(JsonObject o, String k, double d) {
		double[] r = {d, d, d};
		if (o != null && o.has(k) && o.get(k).isJsonArray()) { JsonArray a = o.getAsJsonArray(k); for (int i = 0; i < 3 && i < a.size(); i++) r[i] = a.get(i).getAsDouble(); }
		return r;
	}

	/** Renders model JSON to out x out ARGB pixels; tex maps a texture id ("item/herosword") to PNG bytes. Null if nothing could be drawn. */
	static int[] render(String json, Function<String, byte[]> tex, int out) {
		try {
			JsonObject m = parse(json);
			JsonObject texMap = m.has("textures") ? m.getAsJsonObject("textures") : new JsonObject();
			Map<String, BufferedImage> imgs = new HashMap<>();
			if (!m.has("elements")) { // flat item (parent item/handheld): the sprite itself, scaled to fit
				byte[] b = texMap.has("layer0") ? tex.apply(texMap.get("layer0").getAsString().replace("minecraft:", "")) : null;
				BufferedImage i = b == null ? null : javax.imageio.ImageIO.read(new ByteArrayInputStream(b));
				if (i == null) return null;
				int[] flat = new int[out * out];
				for (int y = 0; y < out; y++) for (int x = 0; x < out; x++) flat[y * out + x] = i.getRGB(x * i.getWidth() / out, y * i.getHeight() / out);
				return flat;
			}
			JsonObject gui = m.has("display") && m.getAsJsonObject("display").has("gui") ? m.getAsJsonObject("display").getAsJsonObject("gui") : null;
			double[] gr = arr(gui, "rotation", 0), gt = arr(gui, "translation", 0), gs = arr(gui, "scale", 1);
			List<Face> faces = new ArrayList<>();
			for (JsonElement ee : m.getAsJsonArray("elements")) {
				JsonObject e = ee.getAsJsonObject();
				double[] f = arr(e, "from", 0), t = arr(e, "to", 0);
				JsonObject er = e.has("rotation") ? e.getAsJsonObject("rotation") : null;
				for (var fe : e.getAsJsonObject("faces").entrySet()) {
					String dir = fe.getKey();
					JsonObject fo = fe.getValue().getAsJsonObject();
					String ref = fo.has("texture") ? fo.get("texture").getAsString() : "";
					for (int guard = 0; ref.startsWith("#") && guard < 8; guard++) ref = texMap.has(ref.substring(1)) ? texMap.get(ref.substring(1)).getAsString() : "";
					if (ref.isEmpty()) continue;
					String id = ref.replace("minecraft:", "");
					BufferedImage img = imgs.computeIfAbsent(id, k -> { try { byte[] b = tex.apply(k); if (b == null) return null; BufferedImage i = javax.imageio.ImageIO.read(new ByteArrayInputStream(b)); return i != null && i.getHeight() > i.getWidth() ? i.getSubimage(0, 0, i.getWidth(), i.getWidth()) : i; } catch (Exception ex) { return null; } });
					if (img == null) continue;
					// corners top-left, top-right, bottom-left as seen from outside the face
					double[][] c = switch (dir) {
						case "north" -> new double[][]{{t[0], t[1], f[2]}, {f[0], t[1], f[2]}, {t[0], f[1], f[2]}};
						case "south" -> new double[][]{{f[0], t[1], t[2]}, {t[0], t[1], t[2]}, {f[0], f[1], t[2]}};
						case "east" -> new double[][]{{t[0], t[1], t[2]}, {t[0], t[1], f[2]}, {t[0], f[1], t[2]}};
						case "west" -> new double[][]{{f[0], t[1], f[2]}, {f[0], t[1], t[2]}, {f[0], f[1], f[2]}};
						case "up" -> new double[][]{{f[0], t[1], f[2]}, {t[0], t[1], f[2]}, {f[0], t[1], t[2]}};
						case "down" -> new double[][]{{f[0], f[1], t[2]}, {t[0], f[1], t[2]}, {f[0], f[1], f[2]}};
						default -> null;
					};
					if (c == null) continue;
					double[] uv = fo.has("uv") ? arr4(fo.getAsJsonArray("uv")) : defaultUv(dir, f, t);
					// uv corners TL, TR, BR, BL; a face rotation shifts them
					double[][] uc = {{uv[0], uv[1]}, {uv[2], uv[1]}, {uv[2], uv[3]}, {uv[0], uv[3]}};
					int k = fo.has("rotation") ? (fo.get("rotation").getAsInt() / 90) & 3 : 0;
					double[][] fuv = {uc[k % 4], uc[(1 + k) % 4], uc[(3 + k) % 4]};
					double[][] p = new double[3][];
					for (int i = 0; i < 3; i++) {
						double[] v = c[i].clone();
						if (er != null) {
							double[] o = arr(er, "origin", 8), a = {0, 0, 0};
							int ax = er.get("axis").getAsString().equals("x") ? 0 : er.get("axis").getAsString().equals("y") ? 1 : 2;
							a[ax] = er.get("angle").getAsDouble();
							double[] rv = rot(new double[]{v[0] - o[0], v[1] - o[1], v[2] - o[2]}, a[0], a[1], a[2]);
							v = new double[]{rv[0] + o[0], rv[1] + o[1], rv[2] + o[2]};
						}
						double[] q = {(v[0] / 16 - 0.5) * gs[0], (v[1] / 16 - 0.5) * gs[1], (v[2] / 16 - 0.5) * gs[2]};
						q = rot(q, gr[0], gr[1], gr[2]);
						p[i] = new double[]{q[0] + gt[0] / 16, q[1] + gt[1] / 16, q[2] + gt[2] / 16};
					}
					double[] A = sub(p[1], p[0]), B = sub(p[2], p[0]);
					double nz = A[0] * B[1] - A[1] * B[0], nl = Math.sqrt(sq(A[1] * B[2] - A[2] * B[1]) + sq(A[2] * B[0] - A[0] * B[2]) + nz * nz);
					faces.add(new Face(p, fuv, img, nl < 1e-9 ? 1 : 0.62 + 0.38 * Math.abs(nz) / nl));
				}
			}
			if (faces.isEmpty()) return null;
			double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
			for (Face fc : faces) for (double[] q : new double[][]{fc.p[0], fc.p[1], fc.p[2], {fc.p[1][0] + fc.p[2][0] - fc.p[0][0], fc.p[1][1] + fc.p[2][1] - fc.p[0][1], 0}}) {
				minX = Math.min(minX, q[0]); maxX = Math.max(maxX, q[0]); minY = Math.min(minY, q[1]); maxY = Math.max(maxY, q[1]);
			}
			int ss = 4, S = out * ss;
			double span = Math.max(maxX - minX, maxY - minY);
			if (span < 1e-6) return null;
			double sc = (S - 2 * ss) / span, ox = (S - (maxX - minX) * sc) / 2 - minX * sc, oy = (S - (maxY - minY) * sc) / 2 + maxY * sc;
			int[] col = new int[S * S];
			double[] zb = new double[S * S];
			java.util.Arrays.fill(zb, -1e18);
			for (Face fc : faces) {
				double[] a0 = fc.p[0];
				double ax = (fc.p[1][0] - a0[0]) * sc, ay = -(fc.p[1][1] - a0[1]) * sc, bx = (fc.p[2][0] - a0[0]) * sc, by = -(fc.p[2][1] - a0[1]) * sc;
				double d = ax * by - ay * bx;
				if (Math.abs(d) < 1e-6) continue;
				double tx = a0[0] * sc + ox, ty = oy - a0[1] * sc;
				double x0 = Math.min(Math.min(tx, tx + ax), Math.min(tx + bx, tx + ax + bx)), x1 = Math.max(Math.max(tx, tx + ax), Math.max(tx + bx, tx + ax + bx));
				double y0 = Math.min(Math.min(ty, ty + ay), Math.min(ty + by, ty + ay + by)), y1 = Math.max(Math.max(ty, ty + ay), Math.max(ty + by, ty + ay + by));
				int iw = fc.img.getWidth(), ih = fc.img.getHeight();
				for (int py = Math.max(0, (int) Math.floor(y0)); py <= Math.min(S - 1, (int) Math.ceil(y1)); py++)
					for (int px = Math.max(0, (int) Math.floor(x0)); px <= Math.min(S - 1, (int) Math.ceil(x1)); px++) {
						double rx = px + 0.5 - tx, ry = py + 0.5 - ty;
						double a = (rx * by - ry * bx) / d, b = (ax * ry - ay * rx) / d;
						if (a < 0 || a > 1 || b < 0 || b > 1) continue;
						double z = a0[2] + a * (fc.p[1][2] - a0[2]) + b * (fc.p[2][2] - a0[2]);
						if (z <= zb[py * S + px]) continue;
						double u = fc.uv[0][0] + a * (fc.uv[1][0] - fc.uv[0][0]) + b * (fc.uv[2][0] - fc.uv[0][0]);
						double v = fc.uv[0][1] + a * (fc.uv[1][1] - fc.uv[0][1]) + b * (fc.uv[2][1] - fc.uv[0][1]);
						int tu = Math.max(0, Math.min(iw - 1, (int) Math.floor(u / 16 * iw))), tv = Math.max(0, Math.min(ih - 1, (int) Math.floor(v / 16 * ih)));
						int argb = fc.img.getRGB(tu, tv);
						if ((argb >>> 24) < 128) continue;
						zb[py * S + px] = z;
						int r = (int) (((argb >> 16) & 255) * fc.shade), g = (int) (((argb >> 8) & 255) * fc.shade), bl = (int) ((argb & 255) * fc.shade);
						col[py * S + px] = 0xFF000000 | r << 16 | g << 8 | bl;
					}
			}
			int[] res = new int[out * out];
			for (int y = 0; y < out; y++) for (int x = 0; x < out; x++) {
				int n = 0, r = 0, g = 0, b = 0;
				for (int j = 0; j < ss; j++) for (int i = 0; i < ss; i++) { int c = col[(y * ss + j) * S + x * ss + i]; if (c != 0) { n++; r += (c >> 16) & 255; g += (c >> 8) & 255; b += c & 255; } }
				if (n > 0) res[y * out + x] = Math.min(255, n * 255 * 2 / (ss * ss)) << 24 | (r / n) << 16 | (g / n) << 8 | (b / n);
			}
			return res;
		} catch (Exception e) { return null; }
	}

	private static double[] arr4(JsonArray a) { return new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble(), a.get(3).getAsDouble()}; }
	private static double[] sub(double[] a, double[] b) { return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }
	private static double sq(double v) { return v * v; }

	private static double[] defaultUv(String dir, double[] f, double[] t) {
		return switch (dir) {
			case "north" -> new double[]{16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]};
			case "south" -> new double[]{f[0], 16 - t[1], t[0], 16 - f[1]};
			case "east" -> new double[]{16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]};
			case "west" -> new double[]{f[2], 16 - t[1], t[2], 16 - f[1]};
			case "up" -> new double[]{f[0], f[2], t[0], t[2]};
			default -> new double[]{f[0], 16 - t[2], t[0], 16 - f[2]};
		};
	}
}
