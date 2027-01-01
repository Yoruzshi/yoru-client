package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.render.Draw3D;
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

	/** local part: box in car space (x right, y up, z forward), colour kind */
	private record Part(double x0, double y0, double z0, double x1, double y1, double z1, int kind) {}
	private static final int BODY = 0, DARK = 1, GLASS = 2, HEAD = 3, TAIL = 4, CHROME = 5, TRIM = 6;

	private static final String[] NAMES = {"Roadster", "Hatch", "Pickup", "Buggy", "Super", "GT", "Sedan", "SUV"};
	private static Part p(double x0, double y0, double z0, double x1, double y1, double z1, int k) { return new Part(x0, y0, z0, x1, y1, z1, k); }

	/** wheel: centre x (mirrored), y, z, radius, width */
	private static final double[][][] WHEELS = {
		{{0.85, 0.36, 1.2, 0.36, 0.26}, {0.85, 0.36, -1.25, 0.36, 0.26}},
		{{0.85, 0.34, 1.05, 0.34, 0.24}, {0.85, 0.34, -1.05, 0.34, 0.24}},
		{{0.9, 0.44, 1.35, 0.44, 0.3}, {0.9, 0.44, -1.35, 0.44, 0.3}},
		{{0.95, 0.5, 1.05, 0.5, 0.36}, {0.95, 0.5, -1.05, 0.5, 0.36}},
		{{0.95, 0.38, 1.35, 0.38, 0.32}, {0.97, 0.4, -1.3, 0.4, 0.36}},
		{{0.88, 0.36, 1.3, 0.36, 0.28}, {0.9, 0.37, -1.25, 0.37, 0.3}},
		{{0.92, 0.38, 1.6, 0.38, 0.28}, {0.92, 0.38, -1.5, 0.38, 0.28}},
		{{1.0, 0.48, 1.45, 0.48, 0.34}, {1.0, 0.48, -1.4, 0.48, 0.34}},
	};
	/** top speed relative to the Top speed setting */
	private static final double[] SPEED = {1.0, 0.85, 0.8, 0.9, 1.25, 1.1, 0.95, 0.85};
	/** eye-level parts are skipped in first person so the camera is not inside the roof */
	private static final double FIRST_PERSON_MAX_Y = 0.95;

	private static final Part[][] MODELS = {
		{ // Roadster: low and long, open cockpit
			p(-0.82, 0.28, -1.9, 0.82, 0.62, 1.9, BODY), p(-0.78, 0.62, 0.35, 0.78, 0.8, 1.9, BODY), p(-0.78, 0.62, -1.9, 0.78, 0.84, -0.7, BODY),
			p(-0.8, 0.62, 0.3, 0.8, 1.08, 0.42, GLASS), p(-0.55, 0.62, -0.62, -0.1, 0.98, -0.15, DARK), p(0.1, 0.62, -0.62, 0.55, 0.98, -0.15, DARK),
			p(-0.74, 0.5, 1.9, -0.42, 0.66, 1.96, HEAD), p(0.42, 0.5, 1.9, 0.74, 0.66, 1.96, HEAD), p(-0.74, 0.5, -1.96, -0.4, 0.66, -1.9, TAIL), p(0.4, 0.5, -1.96, 0.74, 0.66, -1.9, TAIL),
			p(-0.85, 0.24, 1.86, 0.85, 0.34, 2.0, CHROME), p(-0.85, 0.24, -2.0, 0.85, 0.34, -1.86, CHROME), p(-0.08, 0.8, 0.5, 0.08, 0.82, 1.8, TRIM),
		},
		{ // Hatchback: short with a glass cabin
			p(-0.85, 0.3, -1.6, 0.85, 0.88, 1.6, BODY), p(-0.8, 0.88, -1.3, 0.8, 1.48, 0.55, GLASS), p(-0.82, 1.42, -1.32, 0.82, 1.52, 0.58, BODY),
			p(-0.82, 0.88, -1.32, 0.82, 1.42, -1.25, BODY), p(-0.8, 0.88, 0.55, 0.8, 1.0, 1.6, BODY),
			p(-0.76, 0.56, 1.6, -0.4, 0.74, 1.66, HEAD), p(0.4, 0.56, 1.6, 0.76, 0.74, 1.66, HEAD), p(-0.76, 0.6, -1.66, -0.4, 0.78, -1.6, TAIL), p(0.4, 0.6, -1.66, 0.76, 0.78, -1.6, TAIL),
			p(-0.88, 0.26, 1.56, 0.88, 0.36, 1.7, CHROME), p(-0.88, 0.26, -1.7, 0.88, 0.36, -1.56, CHROME),
		},
		{ // Pickup: cab in front, open bed behind
			p(-0.9, 0.44, -2.1, 0.9, 0.74, 1.9, BODY), p(-0.88, 0.74, 0.1, 0.88, 1.5, 1.3, GLASS), p(-0.9, 1.44, 0.08, 0.9, 1.56, 1.32, BODY),
			p(-0.88, 0.74, 1.3, 0.88, 0.98, 1.9, BODY), p(-0.9, 0.74, -2.1, -0.78, 1.08, 0.0, BODY), p(0.78, 0.74, -2.1, 0.9, 1.08, 0.0, BODY), p(-0.78, 0.74, -2.1, 0.78, 1.08, -1.98, BODY),
			p(-0.8, 0.5, 1.9, -0.45, 0.7, 1.96, HEAD), p(0.45, 0.5, 1.9, 0.8, 0.7, 1.96, HEAD), p(-0.82, 0.78, -2.14, -0.5, 0.92, -2.08, TAIL), p(0.5, 0.78, -2.14, 0.82, 0.92, -2.08, TAIL),
			p(-0.94, 0.38, 1.86, 0.94, 0.5, 2.02, CHROME),
		},
		{ // Buggy: open frame with a roll cage
			p(-0.72, 0.45, -1.5, 0.72, 0.62, 1.5, BODY), p(-0.5, 0.62, -0.5, -0.08, 0.95, 0.1, DARK), p(0.08, 0.62, -0.5, 0.5, 0.95, 0.1, DARK),
			p(-0.68, 0.62, 0.7, -0.6, 1.55, 0.78, CHROME), p(0.6, 0.62, 0.7, 0.68, 1.55, 0.78, CHROME), p(-0.68, 0.62, -0.95, -0.6, 1.55, -0.87, CHROME), p(0.6, 0.62, -0.95, 0.68, 1.55, -0.87, CHROME),
			p(-0.68, 1.5, -0.95, 0.68, 1.58, 0.78, TRIM), p(-0.7, 0.62, 1.2, 0.7, 0.8, 1.5, BODY),
			p(-0.6, 0.58, 1.5, -0.3, 0.78, 1.56, HEAD), p(0.3, 0.58, 1.5, 0.6, 0.78, 1.56, HEAD), p(-0.5, 0.6, -1.56, -0.2, 0.74, -1.5, TAIL), p(0.2, 0.6, -1.56, 0.5, 0.74, -1.5, TAIL),
		},
		{ // Supercar: very low wedge, big rear wing
			p(-0.92, 0.2, -2.1, 0.92, 0.55, 2.1, BODY), p(-0.88, 0.5, 0.9, 0.88, 0.63, 2.1, BODY), p(-0.9, 0.55, -2.1, 0.9, 0.82, -0.5, BODY),
			p(-0.72, 0.6, -0.5, 0.72, 1.0, 0.75, GLASS), p(-0.7, 0.96, -0.45, 0.7, 1.02, 0.6, BODY), p(-0.08, 0.6, -0.5, 0.08, 1.02, 0.7, TRIM),
			p(-0.98, 0.3, -0.95, -0.9, 0.5, -0.3, DARK), p(0.9, 0.3, -0.95, 0.98, 0.5, -0.3, DARK), p(-0.98, 0.3, 0.3, -0.9, 0.46, 0.8, DARK), p(0.9, 0.3, 0.3, 0.98, 0.46, 0.8, DARK),
			p(-0.85, 0.46, 2.06, -0.2, 0.54, 2.13, HEAD), p(0.2, 0.46, 2.06, 0.85, 0.54, 2.13, HEAD), p(-0.85, 0.62, -2.15, 0.85, 0.7, -2.08, TAIL),
			p(-0.95, 0.14, 1.9, 0.95, 0.22, 2.25, DARK), p(-0.7, 0.82, -2.0, -0.62, 1.05, -1.9, DARK), p(0.62, 0.82, -2.0, 0.7, 1.05, -1.9, DARK), p(-0.95, 1.03, -2.2, 0.95, 1.1, -1.75, TRIM),
		},
		{ // Sports coupe: long hood, fastback, racing stripe
			p(-0.86, 0.28, -2.0, 0.86, 0.72, 2.0, BODY), p(-0.84, 0.72, 0.5, 0.84, 0.84, 2.0, BODY), p(-0.84, 0.72, -2.0, 0.84, 0.88, -0.95, BODY),
			p(-0.8, 0.72, -0.95, 0.8, 1.22, 0.5, GLASS), p(-0.82, 1.18, -0.9, 0.82, 1.27, 0.35, BODY), p(-0.1, 0.84, 0.5, 0.1, 0.86, 2.0, TRIM), p(-0.1, 1.27, -0.9, 0.1, 1.29, 0.35, TRIM),
			p(-0.78, 0.52, 2.0, -0.4, 0.7, 2.06, HEAD), p(0.4, 0.52, 2.0, 0.78, 0.7, 2.06, HEAD), p(-0.8, 0.62, -2.06, 0.8, 0.74, -2.0, TAIL),
			p(-0.7, 0.3, -2.1, -0.55, 0.4, -2.0, CHROME), p(0.55, 0.3, -2.1, 0.7, 0.4, -2.0, CHROME), p(-0.88, 0.22, 1.96, 0.88, 0.32, 2.1, DARK),
		},
		{ // Luxury sedan: long, chrome trim, formal roofline
			p(-0.92, 0.32, -2.4, 0.92, 0.85, 2.4, BODY), p(-0.88, 0.85, 0.7, 0.88, 0.98, 2.4, BODY), p(-0.88, 0.85, -2.4, 0.88, 1.0, -1.4, BODY),
			p(-0.86, 0.85, -1.4, 0.86, 1.5, 0.7, GLASS), p(-0.88, 1.45, -1.32, 0.88, 1.56, 0.6, BODY),
			p(-0.4, 0.52, 2.4, 0.4, 0.76, 2.47, CHROME), p(-0.85, 0.56, 2.4, -0.45, 0.74, 2.46, HEAD), p(0.45, 0.56, 2.4, 0.85, 0.74, 2.46, HEAD), p(-0.85, 0.62, -2.46, 0.85, 0.74, -2.4, TAIL),
			p(-0.95, 0.62, -2.0, -0.92, 0.67, 2.0, CHROME), p(0.92, 0.62, -2.0, 0.95, 0.67, 2.0, CHROME), p(-0.95, 0.26, 2.36, 0.95, 0.38, 2.5, CHROME), p(-0.95, 0.26, -2.5, 0.95, 0.38, -2.36, CHROME),
			p(-0.04, 0.98, 1.0, 0.04, 1.08, 1.12, CHROME),
		},
		{ // Luxury SUV: tall, wide, big grille and roof rails
			p(-1.0, 0.5, -2.3, 1.0, 1.15, 2.3, BODY), p(-0.98, 1.15, 1.0, 0.98, 1.27, 2.3, BODY), p(-0.96, 1.15, -2.1, 0.96, 1.8, 1.0, GLASS),
			p(-0.98, 1.75, -2.15, 0.98, 1.88, 1.05, BODY), p(-0.9, 1.88, -1.9, -0.82, 1.94, 0.8, CHROME), p(0.82, 1.88, -1.9, 0.9, 1.94, 0.8, CHROME),
			p(-0.55, 0.68, 2.3, 0.55, 1.02, 2.37, CHROME), p(-0.98, 0.78, 2.3, -0.6, 1.0, 2.36, HEAD), p(0.6, 0.78, 2.3, 0.98, 1.0, 2.36, HEAD), p(-0.95, 0.85, -2.36, 0.95, 1.02, -2.3, TAIL),
			p(-1.04, 0.4, -1.2, -0.98, 0.5, 1.0, DARK), p(0.98, 0.4, -1.2, 1.04, 0.5, 1.0, DARK), p(-0.95, 0.3, 2.26, 0.95, 0.5, 2.42, CHROME), p(-0.95, 0.3, -2.42, 0.95, 0.5, -2.26, CHROME),
		},
	};

	private final Setting.Mode car = add(new Setting.Mode("Car", 0, NAMES).tiles(Garage::paintPreview));
	private final Setting.Color paint = add(new Setting.Color("Paint", 0.0f, false));
	private final Setting.Num topSpeed = add(new Setting.Num("Top speed (blocks/s)", 14, 6, 30, 1));
	private final Setting.Bool chase = add(new Setting.Bool("Third person while driving", true));

	private double x, y, z;            // parked position (feet level); follows the player while driving
	private float heading, headingO;   // yaw in degrees, same convention as the player's
	private double speed;              // blocks per tick, negative = reverse
	private float spin, spinO, steer, steerO;
	private boolean driving, spawned;
	private CameraType camBefore;

	/** Debug (CI): draw all cars side by side and override the driving input. */
	public static boolean showcase;
	public static Float debugThrottle;
	public static int debugSteer;

	public Garage() {
		super("Garage", "Eight block-built cars: Roadster, Hatch, Pickup, Buggy, Super (supercar), GT (sports coupe), Sedan (luxury) and SUV (luxury) you can summon and drive. Press the Garage key (G) to summon, get in, get out or call the car back. Only you see it.", Category.COSMETICS, false);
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
		mc.player.setPos(x, mc.player.getY(), z);
		if (chase.value) { camBefore = mc.options.getCameraType(); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); }
		ModuleToasts.say("Garage", "Driving " + car.get() + ". WASD to drive, G to get out.");
	}

	private void exit() {
		driving = false;
		speed = 0;
		Minecraft mc = Minecraft.getInstance();
		if (camBefore != null) { mc.options.setCameraType(camBefore); camBefore = null; }
	}

	@Override
	public void onTick() {
		Minecraft mc = Minecraft.getInstance();
		var pl = mc.player;
		if (pl == null || mc.level == null) return;
		if (!spawned) place(mc);
		headingO = heading; spinO = spin; steerO = steer;
		if (!driving) { speed = 0; return; }
		if (!pl.isAlive()) { exit(); return; }

		boolean screen = mc.gui.screen() != null;
		float fwd = debugThrottle != null ? debugThrottle : screen ? 0 : (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
		float str = debugThrottle != null ? debugSteer : screen ? 0 : (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);

		double max = topSpeed.value * SPEED[car.index] / 20.0;
		if (fwd > 0) speed += speed < 0 ? 0.06 : 0.018;        // braking from reverse is stronger than plain acceleration
		else if (fwd < 0) speed -= speed > 0 ? 0.05 : 0.012;   // brake, then reverse
		else speed *= 0.965;                                   // coast
		speed = Math.max(-max * 0.4, Math.min(max, speed));
		if (Math.abs(speed) < 0.004 && fwd == 0) speed = 0;

		float grip = (float) Math.min(1, Math.abs(speed) / 0.18);        // no turning on the spot
		heading -= str * 3.4f * grip * (speed < 0 ? -1 : 1);
		steer = Mth.lerp(0.4f, steer, str * 26f);
		spin += (float) (speed / 0.36 * 57.3);
		pl.setYRot(Mth.rotLerp(0.25f, pl.getYRot(), heading));

		double hr = Math.toRadians(heading);
		double vx = -Math.sin(hr) * speed, vz = Math.cos(hr) * speed;
		// your own WASD would still push the player a little; take out that push so steering does not drift sideways
		double comp = pl.onGround() ? pl.getSpeed() * 1.327 : 0.02;
		float inF = debugThrottle != null ? 0 : screen ? 0 : (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
		float inS = debugThrottle != null ? 0 : screen ? 0 : (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
		double len = Math.sqrt(inF * inF + inS * inS);
		if (len > 1e-3) {
			double nf = inF * 0.98 / Math.max(1, len), ns = inS * 0.98 / Math.max(1, len);
			double yr = Math.toRadians(pl.getYRot());
			vx -= (ns * Math.cos(yr) - nf * Math.sin(yr)) * comp;
			vz -= (nf * Math.cos(yr) + ns * Math.sin(yr)) * comp;
		}
		var dm = pl.getDeltaMovement();
		pl.setDeltaMovement(vx, dm.y, vz);
		// a wall stops the car: the player did not move, so the speed dies
		double moved = Math.hypot(pl.getX() - x, pl.getZ() - z);
		if (Math.abs(speed) > 0.05 && moved < Math.abs(speed) * 0.25) speed *= 0.5;
		x = pl.getX(); y = pl.getY(); z = pl.getZ();
	}

	// ---------------------------------------------------------------- drawing

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		if (showcase) {
			float yaw = mc.player.getYRot();
			for (int i = 0; i < MODELS.length; i++) {
				double side = (i % 4 - 1.5) * 3.9, dist = 7 + (i / 4) * 5.5;
				double bx = mc.player.getX() - Math.sin(Math.toRadians(yaw)) * dist + Math.cos(Math.toRadians(yaw)) * side;
				double bz = mc.player.getZ() + Math.cos(Math.toRadians(yaw)) * dist + Math.sin(Math.toRadians(yaw)) * side;
				drawCar(pose, buf, i, bx, mc.player.getY(), bz, yaw + 180 + 35, 0, 0, false);
			}
			return;
		}
		if (!spawned) return;
		double rx = driving ? Mth.lerp(pt, mc.player.xo, mc.player.getX()) : x;
		double ry = driving ? Mth.lerp(pt, mc.player.yo, mc.player.getY()) : y;
		double rz = driving ? Mth.lerp(pt, mc.player.zo, mc.player.getZ()) : z;
		boolean first = driving && mc.options.getCameraType().isFirstPerson();
		drawCar(pose, buf, car.index, rx, ry, rz, Mth.rotLerp(pt, headingO, heading), Mth.lerp(pt, spinO, spin), Mth.lerp(pt, steerO, steer), first);
	}

	private int colour(int kind) {
		return switch (kind) {
			case BODY -> paint.rgb(255, 0);
			case TRIM -> shade(paint.rgb(255, 0), 1.25f);
			case DARK -> 0xFF23252C;
			case GLASS -> 0x88A9D6F2;
			case HEAD -> 0xFFFFF0B0;
			case TAIL -> 0xFFD92B2B;
			default -> 0xFFB9BDC9;
		};
	}

	private static int shade(int c, float f) {
		int a = c >>> 24;
		int r = Math.min(255, (int) (((c >> 16) & 255) * f)), g = Math.min(255, (int) (((c >> 8) & 255) * f)), b = Math.min(255, (int) ((c & 255) * f));
		return a << 24 | r << 16 | g << 8 | b;
	}

	private double bx, by, bz, sinH, cosH;

	/** local (lx right, ly up, lz forward) to world */
	private double wx(double lx, double lz) { return bx + lx * -cosH + lz * -sinH; }
	private double wz(double lx, double lz) { return bz + lx * -sinH + lz * cosH; }

	private void drawCar(PoseStack.Pose pose, VertexConsumer buf, int model, double px, double py, double pz, float hd, float spinDeg, float steerDeg, boolean firstPerson) {
		bx = px; by = py; bz = pz;
		double h = Math.toRadians(hd);
		sinH = Math.sin(h); cosH = Math.cos(h);
		for (Part pt : MODELS[model]) {
			if (firstPerson && pt.y1 > FIRST_PERSON_MAX_Y) continue;
			obox(pose, buf, pt.x0, pt.y0, pt.z0, pt.x1, pt.y1, pt.z1, colour(pt.kind));
		}
		for (double[] w : WHEELS[model]) for (int side = -1; side <= 1; side += 2) {
			boolean front = w[2] > 0;
			wheel(pose, buf, side * w[0], w[1], w[2], w[3], w[4] / 2, spinDeg, front ? steerDeg : 0);
		}
	}

	/** box in car space with a fixed light per face (top bright, sides darker) */
	private void obox(PoseStack.Pose pose, VertexConsumer buf, double x0, double y0, double z0, double x1, double y1, double z1, int c) {
		double[][] v = new double[8][];
		for (int i = 0; i < 8; i++) {
			double lx = (i & 1) == 0 ? x0 : x1, ly = (i & 2) == 0 ? y0 : y1, lz = (i & 4) == 0 ? z0 : z1;
			v[i] = new double[] {wx(lx, lz), by + ly, wz(lx, lz)};
		}
		face(pose, buf, v, 2, 3, 7, 6, shade(c, 1.0f));   // top
		face(pose, buf, v, 0, 1, 5, 4, shade(c, 0.45f));  // bottom
		face(pose, buf, v, 4, 5, 7, 6, shade(c, 0.8f));   // front (+z)
		face(pose, buf, v, 0, 1, 3, 2, shade(c, 0.7f));   // back
		face(pose, buf, v, 1, 5, 7, 3, shade(c, 0.6f));   // +x side
		face(pose, buf, v, 0, 4, 6, 2, shade(c, 0.9f));   // -x side
	}

	private static void face(PoseStack.Pose pose, VertexConsumer buf, double[][] v, int a, int b, int c, int d, int col) {
		Draw3D.quad(pose, buf, v[a][0], v[a][1], v[a][2], col, v[b][0], v[b][1], v[b][2], col, v[c][0], v[c][1], v[c][2], col, v[d][0], v[d][1], v[d][2], col);
	}

	/** octagonal wheel; alternating segment tones make the spin readable */
	private void wheel(PoseStack.Pose pose, VertexConsumer buf, double cx, double cy, double cz, double r, double hw, float spinDeg, float steerDeg) {
		double[][] ring = new double[8][2];
		for (int i = 0; i < 8; i++) {
			double a = Math.toRadians(spinDeg + i * 45 + 22.5);
			ring[i][0] = Math.sin(a) * r; ring[i][1] = Math.cos(a) * r; // (y, z) offsets
		}
		double sr = Math.toRadians(steerDeg), ss = Math.sin(sr), sc = Math.cos(sr);
		double[][][] p = new double[2][8][];
		for (int s = 0; s < 2; s++) for (int i = 0; i < 8; i++) {
			double lx = hw * (s == 0 ? -1 : 1), lz = ring[i][1];
			// steering turns the wheel about its own vertical axis
			double rx = lx * sc + lz * ss, rz = -lx * ss + lz * sc;
			p[s][i] = new double[] {wx(cx + rx, cz + rz), by + cy + ring[i][0], wz(cx + rx, cz + rz)};
		}
		for (int i = 0; i < 8; i++) {
			int j = (i + 1) % 8;
			int col = (i & 1) == 0 ? 0xFF1B1C21 : 0xFF2C2E36;
			Draw3D.quad(pose, buf, p[0][i][0], p[0][i][1], p[0][i][2], col, p[0][j][0], p[0][j][1], p[0][j][2], col, p[1][j][0], p[1][j][1], p[1][j][2], col, p[1][i][0], p[1][i][1], p[1][i][2], col);
		}
		for (int s = 0; s < 2; s++) {
			int col = 0xFF3A3D48;
			for (int i = 1; i < 7; i += 2) {
				double[] a = p[s][0], b = p[s][i], c = p[s][i + 1], d = p[s][(i + 2) % 8];
				Draw3D.quad(pose, buf, a[0], a[1], a[2], col, b[0], b[1], b[2], col, c[0], c[1], c[2], col, d[0], d[1], d[2], col);
			}
		}
	}

	// ---------------------------------------------------------------- menu tiles

	/** side view of the model in the tile, from the same part list as the 3D car */
	private static void paintPreview(net.minecraft.client.gui.GuiGraphicsExtractor g, int i, int cx, int cy, boolean selected) {
		if (INSTANCE == null) return;
		float s = 6.2f; // pixels per block (the settings pane is narrow: 6 tiles per row)
		int base = cy + 6; // ground line
		for (Part pt : MODELS[i]) {
			int x0 = Math.round(cx + (float) pt.z0 * s), x1 = Math.round(cx + (float) pt.z1 * s); // front on the right
			int y0 = Math.round(base - (float) pt.y1 * s), y1 = Math.round(base - (float) pt.y0 * s);
			g.fill(x0, y0, Math.max(x1, x0 + 1), Math.max(y1, y0 + 1), INSTANCE.colour(pt.kind));
		}
		for (double[] w : WHEELS[i]) {
			int wx = Math.round(cx + (float) w[2] * s), wy = Math.round(base - (float) w[1] * s), r = Math.max(2, Math.round((float) w[3] * s));
			g.fill(wx - r, wy - r, wx + r, wy + r, 0xFF1B1C21);
			g.fill(wx - r / 2, wy - r / 2, wx + r / 2, wy + r / 2, 0xFF5A5D6B);
		}
	}
}
