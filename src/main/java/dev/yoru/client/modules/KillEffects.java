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
	private final Setting.Mode effect = add(new Setting.Mode("Effect", 0, "Soul Reaper", "Blood Burst", "Sakura Bloom", "Glacial Shatter", "Spectre Spiral", "Flame Pillar", "Shockwave", "Void Collapse", "Celestial Sigil", "Dragon Burst", "Shatter Cubes", "Falling Block", "Light Pillar", "Thunder Strike"));
	private final Setting.Color color = add(new Setting.Color("Color", 0.0f, false));
	private final Setting.Bool sound = add(new Setting.Bool("Sound", true));

	private LivingEntity target;
	private long hitAt;
	private record Impact(double x,double y,double z,double h,long start,String style,int color) {}
	private final List<Impact> impacts = new ArrayList<>();

	public KillEffects() {
		super("Kill Effects", "Fourteen animated 3D finishers (shatter into cubes, a black block that falls on the spot, a light pillar, lightning...) with colors and sound.", Category.COSMETICS, false);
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
		impacts.removeIf(i -> now - i.start() > 1800);
	}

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
			float p=Math.min(1f,(now-q.start())/1800f), f=1-p; double e=1-Math.pow(1-p,3), x=q.x(),y=q.y(),z=q.z(),h=q.h(),spin=(now-q.start())/1000.0*3;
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
			default -> { for(int i=0;i<6;i++){double a=spin*.8+i*Math.PI/3;double[][] pts=new double[7][];double[] w=new double[7];int[] cs=new int[7];for(int j=0;j<7;j++){double t=j/6.0,aa=a+t*.9;pts[j]=new double[]{x+Math.cos(aa)*.65,y+h*(.2+t*.8),z+Math.sin(aa)*.65};w[j]=.045*f;cs[j]=hi;}Draw3D.tube(pose,buf,pts,w,5,cs);}Draw3D.ring(pose,buf,x,y+.03,z,.3+e,.35+e,48,c,hi); }
			}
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
