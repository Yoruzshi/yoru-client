package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.render.World3D;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/**
 * Garage: original block-built cars you can summon and drive. Everything is client-side - the car is drawn by the
 * client and driving just pushes your own player along, so servers see ordinary movement and nobody else sees the car.
 * (A car other players can see would need the mod on the server too.)
 */
public class Garage extends Module implements World3D.Renderer {
	public static Garage INSTANCE;

	private final Setting.Mode car = add(new Setting.Mode("Car", 0, CarModels.NAMES).tiles(Garage::paintPreview));
	private final Setting.Color paint = add(new Setting.Color("Paint", 0.0f, false));
	private final Setting.Num topSpeed = add(new Setting.Num("Top speed (blocks/s)", 14, 6, 30, 1));
	private final Setting.Bool chase = add(new Setting.Bool("Third person while driving", true));

	private double x, y, z;            // parked position (feet level); follows the player while driving
	private float heading, headingO;   // yaw in degrees, same convention as the player's
	private double speed;              // blocks per tick along the car, negative = reverse
	private double vx, vz;             // real horizontal velocity: the car can slide sideways (drift) when it turns hard
	// suspension: body pitch (nose up +) / roll (right side up +) / heave as springs following the road under the four wheels
	private double pitch, pitchO, roll, rollO, heave, heaveO, planeY, planeYO, pv, rv, hvv, slopePitch, lastY, vyPrev;
	private boolean wasGround = true;
	private final double[] wRel = new double[4], wRelO = new double[4], wDraw = new double[4]; // road height under FL, FR, RL, RR relative to the car
	private float spin, spinO, steer, steerO;
	private boolean driving, spawned;
	private CameraType camBefore;
	private boolean wasInvisible;

	/** Debug (CI): draw all cars side by side and override the driving input. */
	public static boolean showcase;
	public static int showOnly = -1;
	public static Float debugThrottle;
	public static int debugSteer;

	public Garage() {
		super("Garage", "Eight original cars with sloped, curved bodies: Roadster, Hatch, Pickup, Buggy, Super (supercar), GT (sports coupe), Sedan (luxury) and SUV (luxury). Press the Garage key (G) to summon, get in, get out or call the car back. Only you see it.", Category.GARAGE, false);
		INSTANCE = this;
	}

	public boolean driving() { return driving; }
	public double speedBlocksPerSecond() { return Math.abs(speed) * 20; }
	public String carName() { return car.get(); }

	@Override
	public void onEnable() { spawned = false; }

	@Override
	public void onDisable() {
		if (driving) exit();
		spawned = false;
	}

	/** The Garage key: switch on + summon, get in when close, get out, or call the car to you when it is far. */
	public void useKey() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		if (!isEnabled()) { setEnabled(true); place(mc); ModuleToasts.say("Garage", car.get() + " is ready. Press G again to get in."); return; }
		if (driving) { exit(); ModuleToasts.say("Garage", "Parked"); return; }
		if (!spawned) place(mc);
		double d = Math.sqrt(mc.player.distanceToSqr(x, y, z));
		if (d > 6) { place(mc); ModuleToasts.say("Garage", "Car called"); return; }
		enter(mc);
	}

	private void place(Minecraft mc) {
		var p = mc.player;
		float yaw = p.getYRot();
		x = p.getX() - Math.sin(Math.toRadians(yaw)) * 3.5;
		z = p.getZ() + Math.cos(Math.toRadians(yaw)) * 3.5;
		y = p.getY();
		heading = headingO = yaw;
		speed = 0; spawned = true;
	}

	private void enter(Minecraft mc) {
		driving = true;
		vx = vz = 0;
		wasInvisible = mc.player.isInvisible();
		mc.player.setPos(x, mc.player.getY(), z);
		if (chase.value) { camBefore = mc.options.getCameraType(); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }
		ModuleToasts.say("Garage", "Driving " + car.get() + ". WASD to drive, G to get out.");
	}

	private void exit() {
		driving = false;
		speed = 0; vx = vz = 0;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) mc.player.setInvisible(wasInvisible); // the driver is hidden while driving so it does not poke through the roof
		if (camBefore != null) { mc.options.setCameraType(camBefore); camBefore = null; }
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		var pl = mc.player;
		if (pl == null || mc.level == null) return;
		if (!spawned) place(mc);
		headingO = heading; spinO = spin; steerO = steer;
		if (!driving) {
			speed = 0; vx = vz = 0;
			y = Math.max(groundAt(mc.level, x, z, y), y - 0.5); // a parked car settles on whatever is under it
			suspension(mc, y, true, 0, 0, 0);
			return;
		}
		if (!pl.isAlive()) { exit(); return; }

		pl.setInvisible(true);
		boolean screen = mc.gui.screen() != null, ground = pl.onGround();
		float fwd = debugThrottle != null ? debugThrottle : screen ? 0 : (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
		float str = debugThrottle != null ? debugSteer : screen ? 0 : (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);

		double max = topSpeed.value * CarModels.SPEED[car.index] / 20.0;
		double hr0 = Math.toRadians(heading), fx0 = -Math.sin(hr0), fz0 = Math.cos(hr0);
		double s0 = vx * fx0 + vz * fz0, s = s0;              // speed along the car before this tick
		if (ground) {
			if (fwd > 0) s += s < 0 ? 0.06 : 0.018;            // braking from reverse is stronger than plain acceleration
			else if (fwd < 0) s -= s > 0 ? 0.05 : 0.012;       // brake, then reverse
			else s *= 0.965;                                   // coast
			s -= 0.02 * Math.sin(slopePitch);                  // uphill slows the car, downhill speeds it up
		}
		s = Math.max(-max * 0.4, Math.min(max, s));
		if (Math.abs(s) < 0.004 && fwd == 0) s = 0;
		vx += fx0 * (s - s0); vz += fz0 * (s - s0);          // the push goes along the old heading

		float turnGrip = (float) Math.min(1, Math.abs(s) / 0.18);      // no turning on the spot
		if (ground) heading -= str * 3.4f * turnGrip * (s < 0 ? -1 : 1);
		steer = Mth.lerp(0.4f, steer, str * 26f);
		pl.setYRot(Mth.rotLerp(0.25f, pl.getYRot(), heading));

		// tyres: whatever velocity is sideways to the new heading is scrubbed off; hard turns at speed let the tail slide
		double hr = Math.toRadians(heading), fx = -Math.sin(hr), fz = Math.cos(hr);
		double sf = vx * fx + vz * fz, lx = vx - fx * sf, lz = vz - fz * sf;
		if (ground) {
			double keep = Math.abs(str) > 0.5 && Math.abs(sf) > max * 0.7 ? 0.88 : 0.68;
			lx *= keep; lz *= keep;
		} else { lx *= 0.995; lz *= 0.995; sf *= 0.995; }
		vx = fx * sf + lx; vz = fz * sf + lz;
		double accel = sf - s0;
		speed = sf;
		spin += (float) (sf / 0.36 * 57.3);

		// your own WASD would still push the player a little; take out that push so steering does not drift sideways
		double comp = ground ? pl.getSpeed() * 1.327 : 0.02;
		float inF = debugThrottle != null ? 0 : screen ? 0 : (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
		float inS = debugThrottle != null ? 0 : screen ? 0 : (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
		double len = Math.sqrt(inF * inF + inS * inS), ox = vx, oz = vz;
		if (len > 1e-3) {
			double nf = inF * 0.98 / Math.max(1, len), ns = inS * 0.98 / Math.max(1, len);
			double yr = Math.toRadians(pl.getYRot());
			ox -= (ns * Math.cos(yr) - nf * Math.sin(yr)) * comp;
			oz -= (nf * Math.cos(yr) + ns * Math.sin(yr)) * comp;
		}
		var dm = pl.getDeltaMovement();
		vyPrev = dm.y;
		pl.setDeltaMovement(ox, dm.y, oz);
		// a wall stops the car: the player did not move, so the speed dies
		double moved = Math.hypot(pl.getX() - x, pl.getZ() - z), vel = Math.hypot(vx, vz);
		if (ground && vel > 0.05 && moved < vel * 0.25) { vx *= 0.5; vz *= 0.5; }
		x = pl.getX(); y = pl.getY(); z = pl.getZ();
		suspension(mc, y, pl.onGround(), vyPrev, accel, Math.toRadians(heading - headingO));
	}

	/** highest solid surface under (px, pz) at or below refY + 1, following the real collision boxes (slabs, stairs...) */
	private static double groundAt(net.minecraft.world.level.Level lv, double px, double pz, double refY) {
		int ix = Mth.floor(px), iz = Mth.floor(pz);
		double fx = px - ix, fz = pz - iz;
		var mp = new net.minecraft.core.BlockPos.MutableBlockPos();
		for (int yy = Mth.floor(refY + 1.0); yy >= Mth.floor(refY) - 3; yy--) {
			mp.set(ix, yy, iz);
			var sh = lv.getBlockState(mp).getCollisionShape(lv, mp);
			if (sh.isEmpty()) continue;
			double[] best = {Double.NEGATIVE_INFINITY};
			sh.forAllBoxes((x1, y1, z1, x2, y2, z2) -> { if (fx >= x1 && fx <= x2 && fz >= z1 && fz <= z2 && y2 > best[0]) best[0] = y2; });
			if (best[0] > Double.NEGATIVE_INFINITY && yy + best[0] <= refY + 1.0) return yy + best[0];
		}
		return refY - 3;
	}

	private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

	/** One tick of suspension: read the road under the four wheels, tilt the body to it, and let springs add squat, dive, lean, bumps and landings. */
	private void suspension(Minecraft mc, double ay, boolean onGround, double vy, double accel, double dHeadRad) {
		pitchO = pitch; rollO = roll; heaveO = heave; planeYO = planeY;
		System.arraycopy(wRel, 0, wRelO, 0, 4);
		double[] g = new double[4];
		double sum = 0;
		for (int i = 0; i < 4; i++) {
			double[] wp = CarModels.wheelPos(car.index, i);
			g[i] = groundAt(mc.level, CarModels.worldX(x, heading, wp[0], wp[1]), CarModels.worldZ(z, heading, wp[0], wp[1]), ay);
			wRel[i] = g[i] - ay; sum += g[i];
		}
		double[] f = CarModels.wheelPos(car.index, 0), r = CarModels.wheelPos(car.index, 2), f2 = CarModels.wheelPos(car.index, 1);
		double wb = Math.max(0.5, Math.abs(f[1] - r[1])), track = Math.max(0.5, Math.abs(f2[0] - f[0]));
		slopePitch = Math.atan2((g[0] + g[1]) / 2 - (g[2] + g[3]) / 2, wb);
		double slopeRoll = Math.atan2((g[1] + g[3]) / 2 - (g[0] + g[2]) / 2, track);
		planeY = clamp(sum / 4 - ay, -0.5, 0.5);
		double pt = clamp(slopePitch + clamp(accel * 3, -0.07, 0.07), -0.6, 0.6);                    // squat on throttle, dive on brakes
		double rt = clamp(slopeRoll + clamp(dHeadRad * speed * 1.6, -0.1, 0.1), -0.6, 0.6);        // lean to the outside of a turn
		pv += 0.16 * (pt - pitch) - 0.28 * pv; pitch += pv;
		rv += 0.16 * (rt - roll) - 0.28 * rv; roll += rv;
		double dy = ay - lastY;
		if (onGround && wasGround && Math.abs(dy) < 0.7) heave -= dy;      // a step up or down: the body lags behind the wheels
		if (onGround && !wasGround) hvv += clamp(vyPrev, -1.5, 0) * 0.7;  // landing squashes the springs
		wasGround = onGround; lastY = ay;
		hvv += 0.18 * (0 - heave) - 0.26 * hvv; heave = clamp(heave + hvv, -0.4, 0.4);
	}

	/** Debug (CI): put the parked car somewhere and let it settle. */
	public void debugPlace(int model, double px, double pz, float head) {
		car.index = model; x = px; z = pz; heading = headingO = head; y = Minecraft.getInstance().player.getY(); spawned = true; speed = 0; vx = vz = 0;
	}

	public String debugState() { return String.format("pitch=%.1f roll=%.1f heave=%.2f speed=%.1f b/s", Math.toDegrees(pitch), Math.toDegrees(roll), heave + planeY, speedBlocksPerSecond()); }

	// ---------------------------------------------------------------- drawing

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		int col = paint.rgb(255, 0);
		if (showcase || showOnly >= 0) {
			float yaw = mc.player.getYRot();
			double sy = Math.sin(Math.toRadians(yaw)), cy = Math.cos(Math.toRadians(yaw));
			for (int i = 0; i < CarModels.SPECS.length; i++) {
				if (showOnly >= 0 && i != showOnly) continue;
				double side = showOnly >= 0 ? 2.2 : (i % 4 - 1.5) * 3.9, dist = showOnly >= 0 ? 7.5 : 7 + (i / 4) * 5.5;
				double bx = mc.player.getX() - sy * dist + cy * side, bz = mc.player.getZ() + cy * dist + sy * side;
				CarModels.setBody(0, 0, 0, null);
				CarModels.draw(pose, buf, i, bx, mc.player.getY(), bz, yaw + 180 + (showOnly >= 0 ? -58 : 35), showOnly >= 0 ? 20 : 0, 0, col, false);
			}
			return;
		}
		if (!spawned) return;
		double rx = driving ? Mth.lerp(pt, mc.player.xo, mc.player.getX()) : x;
		double ry = driving ? Mth.lerp(pt, mc.player.yo, mc.player.getY()) : y;
		double rz = driving ? Mth.lerp(pt, mc.player.zo, mc.player.getZ()) : z;
		boolean first = driving && mc.options.getCameraType().isFirstPerson();
		for (int i = 0; i < 4; i++) wDraw[i] = Mth.lerp(pt, wRelO[i], wRel[i]);
		CarModels.setBody(Mth.lerp(pt, pitchO, pitch), Mth.lerp(pt, rollO, roll), Mth.lerp(pt, heaveO, heave) + Mth.lerp(pt, planeYO, planeY), wDraw);
		CarModels.draw(pose, buf, car.index, rx, ry, rz, Mth.rotLerp(pt, headingO, heading), Mth.lerp(pt, spinO, spin), Mth.lerp(pt, steerO, steer), col, first);
	}

	/** side view in the menu tile, from the same stations as the 3D car */
	private static void paintPreview(net.minecraft.client.gui.GuiGraphicsExtractor g, int i, int cx, int cy, boolean selected) {
		if (INSTANCE != null) CarModels.preview(g, i, cx, cy, INSTANCE.paint.rgb(255, 0));
	}
}
