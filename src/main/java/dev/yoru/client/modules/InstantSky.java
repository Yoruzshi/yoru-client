package dev.yoru.client.modules;

import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicBoolean;

import org.joml.Matrix4f;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;

import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureResources;

/**
 * Applies an OptiFine-style cube sky (3x2 starfield image) with no resource reload: the image is decoded off-thread, uploaded
 * once and drawn as a sky cube by SkyRendererMixin right after the vanilla sky disc. Packs that aren't a plain 3x2 cube sky
 * report UNSUPPORTED and the caller falls back to the normal (reloading) pack route.
 * The cube turns slowly (Sky Packs' drift setting). shortcut: no day/night fade, upgrade by reading the pack's sky*.properties.
 */
public final class InstantSky {
	public enum State { LOADING, ACTIVE, UNSUPPORTED, NONE }

	private record Decoded(int w, int h, int[] argb) {}

	private static volatile String want = "Vanilla";
	private static volatile Decoded ready;
	private static volatile boolean unsupported;
	private static final AtomicBoolean busy = new AtomicBoolean();
	private static String loaded; // pack the GPU data belongs to
	private static TextureResources tex;
	private static GpuBuffer buf;
	/**
	 * Per cube face (vanilla End-sky order: down, north, south, up, east, west): {tile column, tile row, orientation bits}.
	 * Orientation: 1 = swap u/v, 2 = flip u, 4 = flip v (applied in that order). Worked out by matching the pixels along the
	 * cube's seams on real packs (cleanest: Code Geass, cost ~0.5) so the sky is upright and unmirrored.
	 */
	private static final int[][] FACE = {{0, 0, 6}, {2, 0, 0}, {1, 1, 6}, {1, 0, 1}, {0, 1, 5}, {2, 1, 3}};

	/** Test hook: pretend every pack is unsupported so the old reload route (Nuit) can be compared against the cube. */
	public static volatile boolean forceReload;

	/** Degrees per second the whole sky turns around a slightly tilted axis (set by Sky Packs, 0 = still). */
	public static volatile float drift = 1.5f;

	private InstantSky() {}

	public static boolean active() { return tex != null && buf != null && loaded != null && loaded.equals(want); }

	/** Called every tick by Sky Packs with the selected pack. */
	public static State set(String pack) {
		if (pack == null || pack.equals("Vanilla")) { want = "Vanilla"; if (tex != null) free(); return State.NONE; } // client tick: safe to release GPU data
		if (forceReload) return State.UNSUPPORTED;
		if (!pack.equals(want)) { want = pack; unsupported = false; ready = null; }
		if (unsupported) return State.UNSUPPORTED;
		if (ready != null) upload(); // client tick: textures can't be written while a render pass is open
		if (active()) return State.ACTIVE;
		if (ready == null && busy.compareAndSet(false, true)) {
			final String p = pack;
			Thread t = new Thread(() -> {
				try {
					Decoded d = decode(p);
					if (!p.equals(want)) return; // user already picked another one
					if (d == null) unsupported = true; else ready = d;
				} catch (Throwable e) { unsupported = true; }
				finally { busy.set(false); }
			}, "yoru-instant-sky");
			t.setDaemon(true);
			t.start();
		}
		return unsupported ? State.UNSUPPORTED : State.LOADING;
	}

	/** Reads the pack's sky image, sub-sampled to at most ~3072px wide. Null if the pack has none or it isn't a 3x2 cube. */
	private static Decoded decode(String pack) throws Exception {
		var dir = PvpPacks.packsDir().resolve(pack);
		byte[] src = PvpPacks.readAsset(dir, PvpPacks.OPTIFINE_SKY_DIR + "/world0/starfield.png");
		if (src == null) src = PvpPacks.firstFileBytes(dir, PvpPacks.OPTIFINE_SKY_DIR);
		if (src == null) return null;
		var in = javax.imageio.ImageIO.createImageInputStream(new ByteArrayInputStream(src));
		var readers = javax.imageio.ImageIO.getImageReadersByFormatName("png");
		if (!readers.hasNext()) return null;
		var r = readers.next();
		try {
			r.setInput(in, true, true);
			int w = r.getWidth(0), h = r.getHeight(0);
			if (Math.abs(h * 3 - w * 2) > w / 40) return null;
			int k = Math.max(1, (w + 3071) / 3072);
			var par = r.getDefaultReadParam();
			par.setSourceSubsampling(k, k, 0, 0);
			var img = r.read(0, par);
			int iw = img.getWidth() / 3 * 3, ih = img.getHeight() / 2 * 2; // whole tiles only
			int[] px = new int[iw * ih];
			img.getRGB(0, 0, iw, ih, px, 0, iw);
			return new Decoded(iw, ih, px);
		} finally { r.dispose(); in.close(); }
	}

	/** Client thread, outside any render pass: uploads freshly decoded data. */
	private static void upload() {
		Decoded d = ready;
		if (d == null) return;
		ready = null;
		free();
		NativeImage img = new NativeImage(d.w(), d.h(), false);
		for (int y = 0; y < d.h(); y++) for (int x = 0; x < d.w(); x++) img.setPixel(x, y, d.argb()[y * d.w() + x]);
		tex = TextureResources.from2dImage(() -> "yoru instant sky", img);
		buf = buildCube(d.w(), d.h());
		loaded = want;
	}

	private static void free() {
		if (tex != null) tex.close();
		if (buf != null) buf.close();
		tex = null; buf = null; loaded = null;
	}

	private static GpuBuffer buildCube(int w, int h) {
		try (ByteBufferBuilder bb = ByteBufferBuilder.exactlySized(24 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
			BufferBuilder b = new BufferBuilder(bb, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
			for (int i = 0; i < 6; i++) {
				Matrix4f m = new Matrix4f();
				switch (i) {
					case 1 -> m.rotationX((float) (Math.PI / 2));
					case 2 -> m.rotationX((float) (-Math.PI / 2));
					case 3 -> m.rotationX((float) Math.PI);
					case 4 -> m.rotationZ((float) (Math.PI / 2));
					case 5 -> m.rotationZ((float) (-Math.PI / 2));
					default -> { }
				}
				int[] f = FACE[i];
				float ex = 0.5f / w, ey = 0.5f / h; // half-texel inset so linear filtering doesn't bleed the neighbouring tile
				float[][] corner = {{0, 0, -100, -100}, {0, 1, -100, 100}, {1, 1, 100, 100}, {1, 0, 100, -100}};
				for (float[] c : corner) {
					float u = c[0], v = c[1];
					if ((f[2] & 1) != 0) { float t = u; u = v; v = t; }
					if ((f[2] & 2) != 0) u = 1 - u;
					if ((f[2] & 4) != 0) v = 1 - v;
					b.addVertex(m, c[2], -100, c[3]).setUv((f[0] + u) / 3f + (u == 0 ? ex : -ex), (f[1] + v) / 2f + (v == 0 ? ey : -ey)).setColor(-1);
				}
			}
			try (MeshData mesh = b.buildOrThrow()) {
				ByteBuffer vb = mesh.vertexBuffer();
				return RenderSystem.getDevice().createBuffer(() -> "yoru instant sky", 40, vb);
			}
		}
	}

	/** Mixin entry (render thread, inside the sky pass). Returns true when the cube was drawn. */
	public static boolean draw(RenderPass p) {
		if (!active()) return false;
		var idx = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
		GpuBuffer ib = idx.getBuffer(36);
		Matrix4f mv = RenderSystem.getModelViewMatrixCopy();
		float turn = (float) Math.toRadians((System.nanoTime() / 1e9 * drift) % 360.0); // the sky slowly turns: stars, planets and mountains glide by
		mv.rotate(turn, 0.18f, 0.97f, 0.12f);
		var transform = RenderSystem.getDynamicUniforms().writeTransform(mv);
		p.pushDebugGroup(() -> "yoru sky");
		p.setPipeline(RenderSystem.getCompiledPipeline(RenderPipelines.sky(new RenderPipelines.SkyParameters(SkyRenderer.SkyElement.END_SKY)), p.activeSubpass()));
		RenderSystem.bindDefaultUniforms(p);
		p.setUniform("DynamicTransforms", transform);
		p.setUniform("Sampler0", tex.textureView(), tex.sampler());
		p.setVertexBuffer(0, buf.slice());
		p.setIndexBuffer(ib, idx.type());
		p.drawIndexed(36, 1, 0, 0, 0);
		p.popDebugGroup();
		return true;
	}
}
