package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.render.World3D;
import dev.yoru.client.util.Render;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Effect when something you hit dies. */
public class KillEffects extends Module implements World3D.Renderer {
	public static KillEffects INSTANCE;
	private final Setting.Mode effect = add(new Setting.Mode("Effect", 0, "Soul Reaper", "Blood Burst", "Sakura Bloom", "Glacial Shatter", "Spectre Spiral", "Flame Pillar", "Shockwave", "Void Collapse", "Celestial Sigil", "Dragon Burst", "Shatter Cubes", "Falling Block", "Light Pillar", "Thunder Strike", "Hoshi Portal", "Galaxy Burst", "Star Serpent"));
	private final Setting.Color color = add(new Setting.Color("Color", 0.0f, false));
	private final Setting.Bool sound = add(new Setting.Bool("Sound", true));

	private LivingEntity target;
	private long hitAt;
	private record Impact(double x,double y,double z,double h,long start,String style,int color) {}
	private final List<Impact> impacts = new ArrayList<>();

	public KillEffects() {
		super("Kill Effects", "Seventeen animated 3D finishers (shatter into cubes, a black block that falls on the spot, a light pillar, lightning, and three big scenes: Hoshi Portal, Galaxy Burst and Star Serpent) with colors and sound.", Category.COSMETICS, false);
		INSTANCE = this;
	}

	/** Called when the local player starts an attack on a living entity. */
	public void trackTarget(LivingEntity e) {
		if (!isEnabled() || e == null || e == mc.player) return;
		target = e;
		hitAt = System.currentTimeMillis();
	}

	/** Compatibility entry point used by the hit-particle callback. */
	public void target(LivingEntity e) { trackTarget(e); }

	@Override
	public void onTick() {
		long now = System.currentTimeMillis();
		if (target != null) {
			if (mc.level == null || mc.player == null || now - hitAt > 4000) {
				target = null;
			} else if (target.isDeadOrDying() || target.isRemoved()) {
				play(target.getX(), target.getY(), target.getZ(), target.getBbHeight());
				target = null;
			}
		}
		impacts.removeIf(i -> now - i.start() > life(i.style()));
		for (Impact q : impacts) if (big(q.style())) emit(q, (now - q.start()) / 1000.0);
	}

	/** how long a finisher lives in ms: the big scenes take their time */
	private static int life(String style) { return style.equals("Hoshi Portal") || style.equals("Galaxy Burst") || style.equals("Star Serpent") ? 3600 : 1800; }
	private static boolean big(String style) { return life(style) > 2000; }

	/** Public so the HUD/test can preview it. */
	public void play(double x, double y, double z, double h) {
		if (mc.level == null) return;
		var R = Effects.R;
		String chosen = effect.get(); impacts.add(new Impact(x,y,z,Math.max(.8,h),System.currentTimeMillis(),chosen,color.rgb(255,0)));
		switch (chosen) {
			case "Soul Reaper" -> spiral(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, h + 1.5, 60);
			case "Blood Burst" -> { for (int i = 0; i < 50; i++) p(Effects.particle("Color", 0xB00010), x, y + R.nextDouble() * h, z, 0.35); }
			case "Sakura Bloom" -> { for (int i = 0; i < 40; i++) p(ParticleTypes.CHERRY_LEAVES, x, y + R.nextDouble() * h * 1.5, z, 0.25); }
			case "Glacial Shatter" -> { for (int i = 0; i < 50; i++) p(ParticleTypes.SNOWFLAKE, x, y + R.nextDouble() * h, z, 0.3); }
			case "Spectre Spiral" -> spiral(ParticleTypes.END_ROD, x, y, z, h + 2, 70);
			case "Flame Pillar" -> { for (int i = 0; i < 60; i++) mc.level.addParticle(ParticleTypes.FLAME, x + (R.nextDouble() - .5) * .4, y + i * 0.05, z + (R.nextDouble() - .5) * .4, 0, 0.05, 0); }
			case "Void Collapse" -> {
				// A contracting ring: particles begin outside the target and travel inward.
				for (int i = 0; i < 64; i++) {
					double a = Math.PI * 2 * i / 64, radius = 1.35 + R.nextDouble() * 0.35;
					mc.level.addParticle(Effects.particle("Color", color.rgb(255, i / 64f)),
							x + Math.cos(a) * radius, y + 0.25 + R.nextDouble() * Math.max(.5, h), z + Math.sin(a) * radius,
							-Math.cos(a) * 0.28, -0.025, -Math.sin(a) * 0.28);
				}
			}
			case "Celestial Sigil" -> {
				for (int i = 0; i < 48; i++) {
					double a = Math.PI * 2 * i / 48, radius = 0.9;
					mc.level.addParticle(ParticleTypes.END_ROD, x + Math.cos(a) * radius, y + 0.12, z + Math.sin(a) * radius,
							-Math.sin(a) * 0.025, 0.035, Math.cos(a) * 0.025);
					if (i % 3 == 0) mc.level.addParticle(Effects.particle("Color", color.rgb(255, i / 48f)),
							x + Math.cos(a) * radius, y + 0.08, z + Math.sin(a) * radius, 0, 0.02, 0);
				}
			}
			case "Dragon Burst" -> {
				for (int i = 0; i < 56; i++) {
					double a = Math.PI * 2 * R.nextDouble(), speed = 0.12 + R.nextDouble() * 0.32;
					double yy = (R.nextDouble() - 0.25) * Math.max(1, h);
					mc.level.addParticle(ParticleTypes.FLAME, x, y + yy, z, Math.cos(a) * speed, 0.08 + R.nextDouble() * 0.16, Math.sin(a) * speed);
					if (i % 2 == 0) mc.level.addParticle(Effects.particle("Color", color.rgb(255, i / 56f)), x, y + yy, z,
							Math.cos(a) * speed * 1.25, 0.06, Math.sin(a) * speed * 1.25);
				}
			}
			case "Hoshi Portal" -> {
				for (int i = 0; i < 48; i++) { double a = Math.PI * 2 * i / 48; mc.level.addParticle(ParticleTypes.END_ROD, x + Math.cos(a) * 1.6, y + 0.1, z + Math.sin(a) * 1.6, 0, 0.06, 0); }
				for (int i = 0; i < 60; i++) mc.level.addParticle(i % 3 == 0 ? Effects.particle("Color", color.rgb(255, i / 60f)) : ParticleTypes.END_ROD, x + (R.nextDouble() - .5) * .7, y + R.nextDouble() * .6, z + (R.nextDouble() - .5) * .7, 0, 0.12 + R.nextDouble() * .25, 0);
			}
			case "Galaxy Burst" -> {
				for (int arm = 0; arm < 3; arm++) for (int i = 0; i < 40; i++) {
					double t = i / 40.0, a = arm * 2.094 + t * 5, sp = 0.04 + t * 0.2;
					mc.level.addParticle(i % 4 == 0 ? Effects.particle("Color", color.rgb(255, (float) t)) : ParticleTypes.END_ROD, x, y + h * 0.5, z, Math.cos(a) * sp, 0.005, Math.sin(a) * sp);
				}
			}
			case "Star Serpent" -> {
				for (int i = 0; i < 90; i++) { double t = i / 90.0, a = t * Math.PI * 6; mc.level.addParticle(i % 3 == 0 ? Effects.particle("Color", color.rgb(255, (float) t)) : ParticleTypes.END_ROD, x + Math.cos(a) * 0.9, y + t * (h + 3.2), z + Math.sin(a) * 0.9, 0, 0.01, 0); }
			}
			case "Light Pillar" -> { for (int i = 0; i < 40; i++) mc.level.addParticle(ParticleTypes.END_ROD, x + (R.nextDouble() - .5) * .8, y + R.nextDouble() * .5, z + (R.nextDouble() - .5) * .8, 0, 0.12 + R.nextDouble() * .15, 0); }
			case "Thunder Strike" -> { for (int i = 0; i < 30; i++) p(ParticleTypes.ELECTRIC_SPARK, x, y + R.nextDouble() * h, z, 0.5); }
			case "Shatter Cubes", "Falling Block" -> { for (int i = 0; i < 25; i++) p(ParticleTypes.CLOUD, x, y + .1, z, 0.35); }
			default -> { // Shockwave
				for (int i = 0; i < 48; i++) {
					double a = Math.PI * 2 * i / 48;
					mc.level.addParticle(Effects.particle("Color", color.rgb(255, i / 48f)), x, y + 0.1, z, Math.cos(a) * 0.4, 0, Math.sin(a) * 0.4);
				}
			}
		}
		if (sound.value) mc.level.playLocalSound(x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 0.6f, false);
	}


	@Override public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		long now=System.currentTimeMillis();
		for (Impact q: impacts) {
			float p=Math.min(1f,(now-q.start())/(float)life(q.style())), f=1-p; double e=1-Math.pow(1-p,3), x=q.x(),y=q.y(),z=q.z(),h=q.h(),spin=(now-q.start())/1000.0*3;
			int c=World3D.fade(q.color(),f), hi=World3D.fade(Render.lerp(q.color(),0xFFFFFFFF,.65f),f);
			switch(q.style()) {
			case "Soul Reaper" -> { Draw3D.ring(pose,buf,x,y+.03,z,.3+e,.34+e,48,c,hi); Draw3D.cone(pose,buf,x,y,z,.4*f,h+1.2*f,24,i->c,World3D.fade(0xFFB8FFF2,0)); orbit(pose,buf,x,y+h*.5,z,.65,spin,c); }
			case "Blood Burst" -> { Draw3D.ring(pose,buf,x,y+.03,z,.05,1.4*e,48,c,hi); for(int i=0;i<12;i++){double a=i*Math.PI/6+spin,r=.3+e*.6; Draw3D.cone(pose,buf,x+Math.cos(a)*r,y+h*.3,z+Math.sin(a)*r,x+Math.cos(a)*(r+.3),y+h*(.3+f*.8),z+Math.sin(a)*(r+.3),.06,5,c,World3D.fade(0xFFFF3344,0));} }
			case "Sakura Bloom" -> { Draw3D.ring(pose,buf,x,y+h*.35,z,.25+e,.29+e,48,c,hi); for(int i=0;i<20;i++){double a=i*Math.PI/10+spin*.2,r=.3+e; petal(pose,buf,x+Math.cos(a)*r,y+h*.35+Math.sin(a*2+spin)*.2+f*.5,z+Math.sin(a)*r,a,.12,c);} }
			case "Glacial Shatter" -> { Draw3D.ring(pose,buf,x,y+.03,z,.4+e,.45+e,48,c,hi); for(int i=0;i<10;i++){double a=i*Math.PI/5,r=.3+e*.5,px=x+Math.cos(a)*r,pz=z+Math.sin(a)*r; Draw3D.cone(pose,buf,px,y,pz,px+Math.cos(a)*.2,y+h*(.4+f*.8),pz+Math.sin(a)*.2,.12*f+.01,6,c,hi);} }
			case "Spectre Spiral" -> { for(int k=0;k<3;k++){double[][] pts=new double[13][];double[] w=new double[13];int[] cs=new int[13];for(int i=0;i<13;i++){double t=i/12.0,a=spin*(k%2==0?1:-1)+t*Math.PI*4+k*2.09;pts[i]=new double[]{x+Math.cos(a)*(.2+t*.65),y+t*h,z+Math.sin(a)*(.2+t*.65)};w[i]=.035*(1-t*.5);cs[i]=World3D.fade(hi,f);}Draw3D.tube(pose,buf,pts,w,6,cs);} }
			case "Flame Pillar" -> { for(int i=0;i<12;i++){double a=i*Math.PI/6+spin,r=.4+.12*Math.sin(spin*2+i);Draw3D.cone(pose,buf,x+Math.cos(a)*r,y,z+Math.sin(a)*r,x+Math.cos(a)*r*.7,y+h+f*.7,z+Math.sin(a)*r*.7,.12*f+.02,6,c,World3D.fade(0xFFFFE0A0,0));} }
			case "Shockwave" -> { for(int i=0;i<3;i++){double r=.1+e*(1.1+i*.3);Draw3D.ring(pose,buf,x,y+.04+i*.025,z,r,r+.045,56,World3D.fade(c,(float)(f*(1-i*.2))),hi);} }
			case "Void Collapse" -> { for(int i=0;i<4;i++)orbit(pose,buf,x,y+h*(.2+i*.18),z,1.1*(1-e)+.08+i*.07,-spin*(1+i*.2),c);Draw3D.cone(pose,buf,x,y,z,.7*f+.03,h*f+.2,32,i->c,World3D.fade(0xFF000000,0)); }
			case "Celestial Sigil" -> { Draw3D.ring(pose,buf,x,y+.05,z,.9,.94,64,c,hi);Draw3D.ring(pose,buf,x,y+.06,z,.55,.59,64,c,hi);for(int i=0;i<8;i++){double a=spin*.2+i*Math.PI/4;Draw3D.cone(pose,buf,x+Math.cos(a)*.55,y+.08,z+Math.sin(a)*.55,x+Math.cos(a)*.9,y+.08,z+Math.sin(a)*.9,.025,4,c,hi);} }
			case "Shatter Cubes" -> { double t = p * 1.8; for (int i = 0; i < 28; i++) { double a = i * 2.4, sp = .5 + (i * 37 % 10) / 10.0 * .9, up = 1.5 + (i * 13 % 7) * .25, sz = (.13 + (i % 3) * .04) * (f * .7 + .3);
				double cx = x + Math.cos(a) * sp * t, cz = z + Math.sin(a) * sp * t, cy = Math.max(y + sz, y + h * .5 + up * t - 4.6 * t * t);
				Draw3D.box(pose, buf, new net.minecraft.world.phys.AABB(cx - sz, cy - sz, cz - sz, cx + sz, cy + sz, cz + sz), i % 2 == 0 ? c : hi); } }
			case "Falling Block" -> { double t0 = Math.min(1, p / .22), e2 = Math.max(0, (p - .22) / .78); double by = y + (1 - t0 * t0) * 9;
				if (p < .22) Draw3D.box(pose, buf, new net.minecraft.world.phys.AABB(x - .55, by, z - .55, x + .55, by + 1.1, z + .55), 0xFF0C0C12);
				else { double sq = Math.max(.05, .35 * (1 - e2)); Draw3D.box(pose, buf, new net.minecraft.world.phys.AABB(x - .55 - e2 * .2, y, z - .55 - e2 * .2, x + .55 + e2 * .2, y + sq, z + .55 + e2 * .2), World3D.fade(0xFF0C0C12, (float) (1 - e2)));
					for (int i = 0; i < 2; i++) { double r = .3 + e2 * (1.6 + i * .5); Draw3D.ring(pose, buf, x, y + .04 + i * .02, z, r, r + .06, 56, World3D.fade(c, (float) (1 - e2)), hi); } } }
			case "Light Pillar" -> { Draw3D.cone(pose, buf, x, y, z, .55 * f + .05, 16, 24, i -> c, World3D.fade(0xFFFFFFFF, 0)); Draw3D.cone(pose, buf, x, y, z, .25 * f + .03, 16, 16, i -> hi, World3D.fade(0xFFFFFFFF, 0));
				Draw3D.ring(pose, buf, x, y + .04, z, .4 + e * 1.2, .46 + e * 1.2, 48, c, hi); Draw3D.ring(pose, buf, x, y + e * 7, z, .5, .55, 40, c, hi); }
			case "Thunder Strike" -> { long seed = (now - q.start()) / 110; double[][] pts = new double[10][]; double[] w = new double[10]; int[] cs = new int[10];
				for (int i = 0; i < 10; i++) { double t = i / 9.0, off = (i == 0 || i == 9) ? 0 : Math.sin(i * 12.9898 + seed * 78.233) * .55; pts[i] = new double[]{x + off, y + 16 * (1 - t), z + Math.cos(i * 4.1 + seed * 37.7) * .45 * (i == 9 ? 0 : 1)}; w[i] = .07 * f + .01; cs[i] = f > .75 ? 0xFFFFFFFF : hi; }
				Draw3D.tube(pose, buf, pts, w, 5, cs); Draw3D.ring(pose, buf, x, y + .05, z, .2 + e * 1.4, .26 + e * 1.4, 48, c, hi); }
			case "Hoshi Portal" -> portal(pose, buf, x, y, z, h, (now - q.start()) / 1000.0, q.color());
			case "Galaxy Burst" -> galaxy(pose, buf, x, y, z, h, (now - q.start()) / 1000.0, q.color());
			case "Star Serpent" -> serpent(pose, buf, x, y, z, h, (now - q.start()) / 1000.0, q.color());
			default -> { for(int i=0;i<6;i++){double a=spin*.8+i*Math.PI/3;double[][] pts=new double[7][];double[] w=new double[7];int[] cs=new int[7];for(int j=0;j<7;j++){double t=j/6.0,aa=a+t*.9;pts[j]=new double[]{x+Math.cos(aa)*.65,y+h*(.2+t*.8),z+Math.sin(aa)*.65};w[j]=.045*f;cs[j]=hi;}Draw3D.tube(pose,buf,pts,w,5,cs);}Draw3D.ring(pose,buf,x,y+.03,z,.3+e,.35+e,48,c,hi); }
			}
		}
	}
	// ---- the three big scenes (original designs). Each one runs on a timeline in seconds: charge, impact, sustain, collapse.
	// Everything is translucent and layered (wide faint layer, bright core) so it glows; glow sprites always face the camera.

	private static int al(int rgb, double a) { return ((int) Math.max(0, Math.min(255, a * 255)) << 24) | (rgb & 0xFFFFFF); }
	private static int mixc(int a, int b, double t) { return Render.lerp(a | 0xFF000000, b | 0xFF000000, (float) Math.max(0, Math.min(1, t))) & 0xFFFFFF; }
	private static double ease(double t) { t = Math.max(0, Math.min(1, t)); return 1 - Math.pow(1 - t, 3); }
	private static double frac(double v) { return v - Math.floor(v); }

	/** soft round glow that always faces the camera: opaque centre fading to nothing at the rim */
	private static void sprite(PoseStack.Pose pose, VertexConsumer buf, double x, double y, double z, double r, int rgb, double a) {
		if (a <= 0.01 || r <= 0.001) return;
		var cam = World3D.camera();
		double dx = x - cam.x, dy = y - cam.y, dz = z - cam.z, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (len < 0.05) return;
		dx /= len; dy /= len; dz /= len;
		double rx = dz, rz = -dx, rl = Math.sqrt(rx * rx + rz * rz);
		if (rl < 1e-4) { rx = 1; rz = 0; rl = 1; }
		rx /= rl; rz /= rl;
		double ux = dy * rz, uy = dz * rx - dx * rz, uz = -dy * rx; // d x right, right has no y part
		int cc = al(rgb, a), ce = al(rgb, 0), n = 14;
		for (int i = 0; i < n; i++) {
			double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n, c0 = Math.cos(a0) * r, s0 = Math.sin(a0) * r, c1 = Math.cos(a1) * r, s1 = Math.sin(a1) * r;
			Draw3D.quad(pose, buf, x, y, z, cc, x + rx * c0 + ux * s0, y + uy * s0, z + rz * c0 + uz * s0, ce, x + rx * c1 + ux * s1, y + uy * s1, z + rz * c1 + uz * s1, ce, x, y, z, cc);
		}
	}

	/** vertical light column: three nested translucent tubes, brightest in the middle, fading out at the top */
	private static void beam(PoseStack.Pose pose, VertexConsumer buf, double x, double y, double z, double r, double H, int rgb, double a) {
		if (a <= 0.01 || r <= 0.005 || H <= 0.01) return;
		for (int k = 0; k < 3; k++) {
			double rr = r * (1 - k * 0.36), aa = a * (0.22 + k * 0.3);
			int c = al(mixc(rgb, 0xFFFFFF, k * 0.45), aa);
			Draw3D.tube(pose, buf, new double[][] {{x, y, z}, {x, y + H * .5, z}, {x, y + H, z}}, new double[] {rr, rr, rr * .9}, 18, new int[] {c, al(mixc(rgb, 0xFFFFFF, k * 0.45), aa * .8), al(rgb, 0)});
		}
	}

	/** flat light rays fanning out from a point, fading outwards and upwards */
	private static void rays(PoseStack.Pose pose, VertexConsumer buf, double x, double y, double z, double len, double H, int n, double rot, int rgb, double a) {
		if (a <= 0.01 || len <= 0.05) return;
		for (int i = 0; i < n; i++) {
			double an = rot + i * Math.PI * 2 / n, ca = Math.cos(an), sa = Math.sin(an), wdt = 0.16;
			Draw3D.quad(pose, buf, x + ca * .3 - sa * wdt * .3, y, z + sa * .3 + ca * wdt * .3, al(rgb, a),
				x + ca * len - sa * wdt, y, z + sa * len + ca * wdt, al(rgb, 0),
				x + ca * len + sa * wdt, y + H * .5, z + sa * len - ca * wdt, al(rgb, 0),
				x + ca * .3 + sa * wdt * .3, y + H, z + sa * .3 - ca * wdt * .3, al(rgb, 0));
		}
	}

	/** part of a flat ring, start angle and sweep in radians */
	private static void arc(PoseStack.Pose pose, VertexConsumer buf, double x, double y, double z, double r1, double r2, double start, double sweep, int cIn, int cOut) {
		int segs = Math.max(1, (int) Math.ceil(sweep / (Math.PI * 2) * 64));
		for (int i = 0; i < segs; i++) {
			double a0 = start + sweep * i / segs, a1 = start + sweep * (i + 1) / segs;
			Draw3D.quad(pose, buf, x + Math.cos(a0) * r1, y, z + Math.sin(a0) * r1, cIn, x + Math.cos(a1) * r1, y, z + Math.sin(a1) * r1, cIn,
				x + Math.cos(a1) * r2, y, z + Math.sin(a1) * r2, cOut, x + Math.cos(a0) * r2, y, z + Math.sin(a0) * r2, cOut);
		}
	}

	/** 4-point sparkle in two crossing vertical planes and one flat one */
	private static void star(PoseStack.Pose pose, VertexConsumer buf, double x, double y, double z, double s, int c) {
		Draw3D.quad(pose, buf, x, y + s, z, c, x + s * .2, y, z, c, x, y - s, z, c, x - s * .2, y, z, c);
		Draw3D.quad(pose, buf, x - s, y, z, c, x, y + s * .2, z, c, x + s, y, z, c, x, y - s * .2, z, c);
		Draw3D.quad(pose, buf, x, y + s, z, c, x, y, z + s * .2, c, x, y - s, z, c, x, y, z - s * .2, c);
		Draw3D.quad(pose, buf, x, y, z - s, c, x, y + s * .2, z, c, x, y, z + s, c, x, y - s * .2, z, c);
	}

	private static void cube(PoseStack.Pose pose, VertexConsumer buf, double x, double y, double z, double s, int c) {
		Draw3D.box(pose, buf, new net.minecraft.world.phys.AABB(x - s, y - s, z - s, x + s, y + s, z + s), c);
	}

	/** crescent moon standing in a vertical plane, rotated by rot */
	private static void moon(PoseStack.Pose pose, VertexConsumer buf, double x, double y, double z, double rm, double rot, int rgb, double a) {
		int n = 22;
		double[][] pts = new double[n][]; double[] w = new double[n]; int[] cs = new int[n];
		for (int i = 0; i < n; i++) {
			double u = i / (n - 1.0), t = -2.3 + u * 4.6;
			pts[i] = new double[] {x + Math.cos(rot) * Math.cos(t) * rm, y + Math.sin(t) * rm, z + Math.sin(rot) * Math.cos(t) * rm};
			w[i] = .02 + .2 * rm * Math.pow(Math.sin(Math.PI * u), .8);
			cs[i] = al(rgb, a);
		}
		Draw3D.tube(pose, buf, pts, w, 8, cs);
	}

	// ---------------- Hoshi Portal: a rune circle draws itself, a light column erupts, a moon rises over it

	private static void portal(PoseStack.Pose pose, VertexConsumer buf, double x, double y, double z, double h, double T, int col) {
		double charge = Math.min(1, T / .6), ce = ease(charge), alive = T < 2.9 ? 1 : Math.max(0, 1 - (T - 2.9) / .7);
		int hi = mixc(col, 0xFFFFFF, .6), white = 0xFFFFFF;
		double R = 1.9 * ce, spin = T * 1.2;
		// ground: soft glow, the circle drawn progressively, runes
		Draw3D.ring(pose, buf, x, y + .03, z, .01, R * 1.3, 40, al(col, .35 * alive * ce), al(col, 0));
		arc(pose, buf, x, y + .05, z, R, R + .08, spin * .3, Math.PI * 2 * charge, al(hi, .95 * alive), al(col, .9 * alive));
		arc(pose, buf, x, y + .055, z, R * .72, R * .72 + .05, -spin * .5, Math.PI * 2 * charge, al(hi, .9 * alive), al(col, .8 * alive));
		arc(pose, buf, x, y + .06, z, R * .4, R * .4 + .05, spin * .8, Math.PI * 2 * charge, al(hi, .9 * alive), al(col, .8 * alive));
		for (int tri = 0; tri < 2; tri++) for (int i = 0; i < 3; i++) {
			double a0 = spin * .35 + tri * Math.PI / 3 + i * Math.PI * 2 / 3, a1 = a0 + Math.PI * 2 / 3, r = R * .72;
			Draw3D.cone(pose, buf, x + Math.cos(a0) * r, y + .07, z + Math.sin(a0) * r, x + Math.cos(a1) * r, y + .07, z + Math.sin(a1) * r, .03, 4, al(hi, .95 * alive), al(hi, .95 * alive));
		}
		int runes = (int) (24 * charge);
		for (int i = 0; i < runes; i++) {
			double a = -spin * .4 + i * Math.PI / 12;
			Draw3D.cone(pose, buf, x + Math.cos(a) * R * .8, y + .07, z + Math.sin(a) * R * .8, x + Math.cos(a) * R * .96, y + .07, z + Math.sin(a) * R * .96, .03, 4, al(white, .9 * alive), al(hi, .7 * alive));
		}
		sprite(pose, buf, x, y + .3, z, 1.2 * ce, col, .5 * charge * alive);
		double tI = T - .6;
		if (tI < 0) return;
		// impact: flash and shock rings
		if (tI < .5) sprite(pose, buf, x, y + 1, z, 8 * (1 - tI / .5) + 1, white, .95 * (1 - tI / .5));
		for (int k = 0; k < 3; k++) {
			double rr = .3 + tI * (7 + k * 3), fa = 1 - tI / 1.3 - k * .08;
			if (fa > 0) arc(pose, buf, x, y + .08 + k * .02, z, rr, rr + .16 + k * .05, 0, Math.PI * 2, al(hi, .85 * fa), al(col, 0));
		}
		// the column
		double H = Math.min(1, tI / .25) * 46, rb = (.55 + .07 * Math.sin(T * 14)) * (tI < .12 ? 1.9 : 1) * alive;
		beam(pose, buf, x, y, z, rb, H, col, .95 * alive);
		rays(pose, buf, x, y + .06, z, 3.4 * alive, 15, 10, T * .5, hi, .42 * alive);
		sprite(pose, buf, x, y + .5, z, 2.6 * alive, col, .55 * alive);
		sprite(pose, buf, x, y + .5, z, 1.0 * alive, white, .85 * alive);
		// two ribbons spiralling up the column and 22 cubes drifting up it
		for (int k = 0; k < 2; k++) {
			int n = 36; double[][] pts = new double[n][]; double[] w = new double[n]; int[] cs = new int[n];
			for (int i = 0; i < n; i++) {
				double u = i / (n - 1.0), a = u * Math.PI * 7 + T * 1.6 + k * Math.PI, r = 1.0 - .25 * u;
				pts[i] = new double[] {x + Math.cos(a) * r, y + .1 + u * H * .55, z + Math.sin(a) * r};
				w[i] = .02 + .07 * Math.sin(Math.PI * u) * alive; cs[i] = al(mixc(col, white, .5), .85 * (1 - u * u) * alive);
			}
			Draw3D.tube(pose, buf, pts, w, 6, cs);
		}
		for (int i = 0; i < 22; i++) {
			double t = frac(T * .32 + i / 22.0), a = i * 2.4 + T * 2.3, r = .55 + .35 * Math.abs(Math.sin(i * 1.3)), sz = .07 + (i % 3) * .035;
			double cx = x + Math.cos(a) * r, cy = y + .3 + t * 15, cz = z + Math.sin(a) * r, fa = (1 - t * t * t) * alive;
			cube(pose, buf, cx, cy, cz, sz, al(i % 2 == 0 ? hi : white, .95 * fa));
			sprite(pose, buf, cx, cy, cz, sz * 5, col, .35 * fa);
		}
		// the moon, with a halo and twinkling stars around it
		double mE = ease((tI - .25) / .5);
		if (mE > 0) {
			double my = y + h + 4.6, rot = T * .6;
			sprite(pose, buf, x, my, z, 3.2 * mE, col, .35 * mE * alive);
			moon(pose, buf, x, my, z, 1.1 * mE, rot, mixc(hi, white, .5), .95 * alive);
			for (int i = 0; i < 7; i++) {
				double a = i * 0.9 + T * .5, rr = 1.7 + .5 * Math.sin(i * 2.1), tw = .55 + .45 * Math.sin(T * 6 + i * 1.7);
				double sx = x + Math.cos(a) * rr, sy = my + Math.sin(i * 1.9 + T) * .7, sz = z + Math.sin(a) * rr;
				star(pose, buf, sx, sy, sz, (.1 + (i % 3) * .05) * tw * mE, al(white, .95 * alive));
				sprite(pose, buf, sx, sy, sz, .35 * tw * mE, hi, .4 * alive);
			}
		}
	}

	// ---------------- Galaxy Burst: a tilted spiral galaxy of stars and nebula opens over the spot, then collapses into a flash

	private static void galaxy(PoseStack.Pose pose, VertexConsumer buf, double x, double y, double z, double h, double T, int col) {
		double grow = ease(T / .9), collapse = T < 2.8 ? 1 : Math.max(.02, 1 - (T - 2.8) / .8), rs = grow * collapse, alive = T < 3.1 ? 1 : Math.max(0, 1 - (T - 3.1) / .5);
		double cy = y + h + 2.8 + .5 * grow;
		int white = 0xFFFFFF, pink = mixc(col, 0xFF7AD9, .5), blue = 0x6E9BFF, violet = 0x9A6BFF;
		var cam = World3D.camera();
		double az = Math.atan2(cam.z - z, cam.x - x), s = Math.sin(Math.toRadians(52)), c = Math.cos(Math.toRadians(52));
		double e1x = -Math.sin(az), e1z = Math.cos(az), e2x = c * Math.cos(az), e2y = -s, e2z = c * Math.sin(az);
		if (T < .35) sprite(pose, buf, x, y + 1.5, z, 9 * (1 - T / .35) + 1, white, .9 * (1 - T / .35));
		// a thin beam ties the galaxy to the spot, and a glow sits on the ground
		beam(pose, buf, x, y, z, .12 * grow * alive, cy - y, pink, .7 * alive);
		Draw3D.ring(pose, buf, x, y + .04, z, .01, 2.2 * grow, 36, al(pink, .3 * alive), al(pink, 0));
		arc(pose, buf, x, y + .06, z, 1.6 * grow, 1.66 * grow, T * .5, Math.PI * 2, al(white, .8 * alive), al(pink, .6 * alive));
		// nebula clouds along the arms
		for (int arm = 0; arm < 3; arm++) for (int j = 0; j < 10; j++) {
			double t = .12 + j * .09, r = t * 3.6 * rs, an = arm * 2.094 + t * 7 + T * .6;
			double px = x + (Math.cos(an) * e1x + Math.sin(an) * e2x) * r, py = cy + Math.sin(an) * e2y * r, pz = z + (Math.cos(an) * e1z + Math.sin(an) * e2z) * r;
			sprite(pose, buf, px, py, pz, .55 + t * .6, arm == 0 ? violet : arm == 1 ? pink : blue, .2 * alive);
		}
		// 4 arms of stars that twinkle
		for (int arm = 0; arm < 4; arm++) for (int j = 0; j < 60; j++) {
			double t = (j + .5) / 60, r = (.12 + t * 3.7 + Math.sin(j * 7.3 + arm) * .1) * rs;
			double an = arm * Math.PI / 2 + t * 7 + T * .6 + Math.sin(j * 12.9 + arm * 78.2) * .22 * t;
			double px = x + (Math.cos(an) * e1x + Math.sin(an) * e2x) * r, py = cy + Math.sin(an) * e2y * r, pz = z + (Math.cos(an) * e1z + Math.sin(an) * e2z) * r;
			double tw = .6 + .5 * Math.sin(T * 9 + j * 1.3 + arm), sz = (.03 + .04 * (1 - t)) * tw * (j % 7 == 0 ? 1.7 : 1);
			int sc = t < .3 ? mixc(white, pink, t / .3) : t < .65 ? mixc(pink, blue, (t - .3) / .35) : mixc(blue, violet, (t - .65) / .35);
			cube(pose, buf, px, py, pz, sz, al(sc, .95 * alive));
			if (j % 4 == 0) sprite(pose, buf, px, py, pz, sz * 6, sc, .3 * alive * tw);
		}
		// bright core
		sprite(pose, buf, x, cy, z, 2.0 * rs + .2, pink, .5 * alive);
		sprite(pose, buf, x, cy, z, 1.0 * rs + .1, white, .85 * alive);
		sprite(pose, buf, x, cy, z, .4 * rs + .05, white, 1.0 * alive);
		// shooting stars
		for (int k = 0; k < 3; k++) {
			double t = frac(T * .8 + k / 3.0), an = k * 2.1 + .5, dxs = Math.cos(an), dzs = Math.sin(an);
			double sx = x + dxs * (-4.5 + 9 * t), sz = z + dzs * (-4.5 + 9 * t), sy = cy + 1.4 + k * .5 - t * 1.6;
			double[][] pts = new double[6][]; double[] w = new double[6]; int[] cs = new int[6];
			for (int i = 0; i < 6; i++) { double back = i * .22; pts[i] = new double[] {sx - dxs * back, sy + back * .18, sz - dzs * back}; w[i] = .05 * (1 - i / 6.0); cs[i] = al(white, .9 * (1 - i / 5.0) * alive * Math.sin(Math.PI * t)); }
			Draw3D.tube(pose, buf, pts, w, 5, cs);
		}
		if (T > 2.8) { double tb = T - 2.8; sprite(pose, buf, x, cy, z, 1 + tb * 7, white, Math.max(0, .9 - tb * 1.2)); arc(pose, buf, x, cy, z, tb * 6, tb * 6 + .2, 0, Math.PI * 2, al(pink, Math.max(0, .8 - tb)), al(pink, 0)); }
	}

	// ---------------- Star Serpent: two energy serpents coil up out of a summoning circle, burst into stars at the top and dissolve

	private static double[] snakeAt(double x, double y, double z, double H, int k, double s, double T) {
		double a = s * Math.PI * 7 + k * Math.PI + T * .8, r = 1.1 * (1 - .35 * s) + .1 * Math.sin(s * 20 + T * 5);
		return new double[] {x + Math.cos(a) * r, y + .15 + s * H, z + Math.sin(a) * r};
	}

	private static double snakeHead(double T) { return ease(T / 1.5); }
	private static double snakeTail(double T) { double hd = snakeHead(T), t = hd - .6; if (T > 2.0) t = Math.max(t, (T - 2.0) / 1.2 * hd); return Math.max(0, Math.min(hd, t)); }

	private static void serpent(PoseStack.Pose pose, VertexConsumer buf, double x, double y, double z, double h, double T, int col) {
		double H = h + 3.6, alive = T < 3.2 ? 1 : Math.max(0, 1 - (T - 3.2) / .4), head = snakeHead(T), tailS = snakeTail(T);
		int white = 0xFFFFFF, hi = mixc(col, white, .6);
		// summoning circle
		double ce = ease(T / .5), spin = T * 1.5;
		Draw3D.ring(pose, buf, x, y + .03, z, .01, 2.0 * ce, 36, al(col, .32 * alive), al(col, 0));
		arc(pose, buf, x, y + .05, z, 1.5 * ce, 1.58 * ce, spin * .3, Math.PI * 2, al(hi, .9 * alive), al(col, .8 * alive));
		arc(pose, buf, x, y + .055, z, 1.0 * ce, 1.05 * ce, -spin * .4, Math.PI * 2, al(hi, .8 * alive), al(col, .7 * alive));
		for (int i = 0; i < 12; i++) { double a = spin * .2 + i * Math.PI / 6; Draw3D.cone(pose, buf, x + Math.cos(a) * 1.05 * ce, y + .06, z + Math.sin(a) * 1.05 * ce, x + Math.cos(a) * 1.5 * ce, y + .06, z + Math.sin(a) * 1.5 * ce, .025, 4, al(white, .8 * alive), al(hi, .6 * alive)); }
		sprite(pose, buf, x, y + .4, z, 1.6 * ce, col, .5 * alive);
		beam(pose, buf, x, y, z, .16 * ce * alive, H + 1, col, .5 * alive); // a faint column the snakes wind around
		if (head - tailS < .02) return;
		for (int k = 0; k < 2; k++) {
			int n = 46; double[][] pts = new double[n][]; double[] w = new double[n], w2 = new double[n], w3 = new double[n]; int[] c1 = new int[n], c2 = new int[n], c3 = new int[n];
			for (int i = 0; i < n; i++) {
				double u = i / (n - 1.0), sv = tailS + (head - tailS) * u;
				pts[i] = snakeAt(x, y, z, H, k, sv, T);
				double body = .03 + .17 * Math.min(1, u * 1.4) * (u > .93 ? .75 : 1);
				w[i] = body; w2[i] = body * 1.9; w3[i] = body * .4;
				c1[i] = al(mixc(col, white, u * .55), .92 * alive); c2[i] = al(col, .28 * alive * (.3 + u)); c3[i] = al(white, .95 * alive);
			}
			Draw3D.tube(pose, buf, pts, w2, 8, c2);
			Draw3D.tube(pose, buf, pts, w, 8, c1);
			Draw3D.tube(pose, buf, pts, w3, 5, c3);
			// head: a cone pointing along the path, a glow and two eyes
			double[] a = pts[n - 1], b = pts[n - 3], dx = {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
			double len = Math.max(1e-6, Math.sqrt(dx[0] * dx[0] + dx[1] * dx[1] + dx[2] * dx[2])); dx[0] /= len; dx[1] /= len; dx[2] /= len;
			Draw3D.cone(pose, buf, a[0], a[1], a[2], a[0] + dx[0] * .55, a[1] + dx[1] * .55, a[2] + dx[2] * .55, .2, 8, al(white, .95 * alive), al(col, .9 * alive));
			sprite(pose, buf, a[0] + dx[0] * .3, a[1] + dx[1] * .3, a[2] + dx[2] * .3, .9, col, .55 * alive);
			double px = -dx[2], pz = dx[0], pl = Math.max(1e-4, Math.hypot(px, pz));
			for (int e = -1; e <= 1; e += 2) sprite(pose, buf, a[0] + dx[0] * .22 + px / pl * .11 * e, a[1] + dx[1] * .22 + .08, a[2] + dx[2] * .22 + pz / pl * .11 * e, .1, white, 1.0 * alive);
			// sparkles riding the body
			for (int i = 0; i < 7; i++) { double[] q = pts[Math.min(n - 1, 3 + i * 6)]; double tw = .5 + .5 * Math.sin(T * 8 + i * 1.9 + k); star(pose, buf, q[0], q[1], q[2], .09 * tw, al(white, .9 * alive)); }
		}
		// burst at the top when the snakes arrive
		double tb = T - 1.5;
		if (tb > 0 && tb < 1.0) {
			double[] top = snakeAt(x, y, z, H, 0, 1, T);
			sprite(pose, buf, x, top[1], z, 1 + tb * 6, white, .85 * (1 - tb));
			arc(pose, buf, x, top[1], z, tb * 5, tb * 5 + .18, 0, Math.PI * 2, al(hi, .8 * (1 - tb)), al(col, 0));
			for (int i = 0; i < 10; i++) { double an = i * .63 + tb, rr = tb * 3.2; star(pose, buf, x + Math.cos(an) * rr, top[1] + Math.sin(i * 1.7) * .8 * tb, z + Math.sin(an) * rr, .16 * (1 - tb), al(white, .9 * (1 - tb))); }
		}
	}

	/** per-tick particles that go with the big scenes (so they stay busy the whole time, not just at the start) */
	private void emit(Impact q, double T) {
		if (mc.level == null) return;
		var R = Effects.R;
		double x = q.x(), y = q.y(), z = q.z(), h = q.h();
		int col = q.color() & 0xFFFFFF;
		switch (q.style()) {
			case "Hoshi Portal" -> {
				if (T < .6) for (int i = 0; i < 4; i++) { double a = R.nextDouble() * Math.PI * 2; mc.level.addParticle(ParticleTypes.ENCHANT, x, y + 1.2, z, Math.cos(a) * 1.9, -.6 + R.nextDouble(), Math.sin(a) * 1.9); }
				else if (T < 3.0) {
					for (int i = 0; i < 5; i++) { double a = R.nextDouble() * Math.PI * 2, r = R.nextDouble() * .7; mc.level.addParticle(ParticleTypes.END_ROD, x + Math.cos(a) * r, y + R.nextDouble() * 10, z + Math.sin(a) * r, 0, .08 + R.nextDouble() * .12, 0); }
					for (int i = 0; i < 2; i++) { double a = R.nextDouble() * Math.PI * 2; mc.level.addParticle(ParticleTypes.ENCHANT, x, y + 1 + R.nextDouble() * 5, z, Math.cos(a) * 2.2, R.nextDouble() - .2, Math.sin(a) * 2.2); }
					if (R.nextInt(3) == 0) mc.level.addParticle(Effects.particle("Color", col), x + (R.nextDouble() - .5) * 3, y + .1, z + (R.nextDouble() - .5) * 3, 0, .12, 0);
				}
			}
			case "Galaxy Burst" -> {
				double cy = y + h + 3.3;
				for (int i = 0; i < 6; i++) { double a = R.nextDouble() * Math.PI * 2, r = R.nextDouble() * 3.4; mc.level.addParticle(R.nextInt(3) == 0 ? Effects.particle("Color", col) : ParticleTypes.END_ROD, x + Math.cos(a) * r, cy + (R.nextDouble() - .5) * 1.4, z + Math.sin(a) * r, -Math.sin(a) * .03, 0, Math.cos(a) * .03); }
				if (T < 2.8) mc.level.addParticle(ParticleTypes.ENCHANT, x, cy, z, (R.nextDouble() - .5) * 5, (R.nextDouble() - .5) * 3, (R.nextDouble() - .5) * 5);
			}
			case "Star Serpent" -> {
				double H = h + 3.6, hd = snakeHead(T);
				if (T < 2.6) for (int k = 0; k < 2; k++) {
					double[] a = snakeAt(x, y, z, H, k, hd, T);
					for (int i = 0; i < 3; i++) mc.level.addParticle(i == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD, a[0] + (R.nextDouble() - .5) * .3, a[1] + (R.nextDouble() - .5) * .3, a[2] + (R.nextDouble() - .5) * .3, (R.nextDouble() - .5) * .03, -.01, (R.nextDouble() - .5) * .03);
				}
			}
			default -> { }
		}
	}

	private static void orbit(PoseStack.Pose p,VertexConsumer b,double x,double y,double z,double r,double a,int c){double[][] pts=new double[25][];double[] w=new double[25];int[] cs=new int[25];for(int i=0;i<25;i++){double t=i*Math.PI*2/24+a;pts[i]=new double[]{x+Math.cos(t)*r,y+Math.sin(t)*r*.28,z+Math.sin(t)*r};w[i]=.018;cs[i]=c;}Draw3D.tube(p,b,pts,w,5,cs);}
	private static void petal(PoseStack.Pose p,VertexConsumer b,double x,double y,double z,double a,double s,int c){double dx=Math.cos(a)*s,dz=Math.sin(a)*s,wx=-Math.sin(a)*s*.45,wz=Math.cos(a)*s*.45;Draw3D.quad(p,b,x-dx,y,z-dz,c,x+wx,y+s*.35,z+wz,c,x+dx,y,z+dz,c,x-wx,y-s*.35,z-wz,c);}

	private void spiral(ParticleOptions o, double x, double y, double z, double h, int n) {
		for (int i = 0; i < n; i++) {
			double t = i / (double) n, a = t * Math.PI * 6;
			mc.level.addParticle(o, x + Math.cos(a) * 0.6 * (1 - t), y + t * h, z + Math.sin(a) * 0.6 * (1 - t), 0, 0.02, 0);
		}
	}

	private void p(ParticleOptions o, double x, double y, double z, double spread) {
		var R = Effects.R;
		mc.level.addParticle(o, x, y, z, (R.nextDouble() - .5) * spread, R.nextDouble() * spread * 0.6, (R.nextDouble() - .5) * spread);
	}
}
