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
	private double speed;              // blocks per tick, negative = reverse
	private float spin, spinO, steer, steerO;
	private boolean driving, spawned;
	private CameraType camBefore;

	/** Debug (CI): draw all cars side by side and override the driving input. */
	public static boolean showcase;
	public static int showOnly = -1;
	public static Float debugThrottle;
	public static int debugSteer;

	public Garage() {
		super("Garage", "Eight original cars with sloped, curved bodies: Roadster, Hatch, Pickup, Buggy, Super (supercar), GT (sports coupe), Sedan (luxury) and SUV (luxury). Press the Garage key (G) to summon, get in, get out or call the car back. Only you see it.", Category.COSMETICS, false);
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

		double max = topSpeed.value * CarModels.SPEED[car.index] / 20.0;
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
		int col = paint.rgb(255, 0);
		if (showcase || showOnly >= 0) {
			float yaw = mc.player.getYRot();
			double sy = Math.sin(Math.toRadians(yaw)), cy = Math.cos(Math.toRadians(yaw));
			for (int i = 0; i < CarModels.SPECS.length; i++) {
				if (showOnly >= 0 && i != showOnly) continue;
				double side = showOnly >= 0 ? -2.6 : (i % 4 - 1.5) * 3.9, dist = showOnly >= 0 ? 5.5 : 7 + (i / 4) * 5.5;
				double bx = mc.player.getX() - sy * dist + cy * side, bz = mc.player.getZ() + cy * dist + sy * side;
				CarModels.draw(pose, buf, i, bx, mc.player.getY(), bz, yaw + 180 + (showOnly >= 0 ? 62 : 35), showOnly >= 0 ? 20 : 0, 0, col, false);
			}
			return;
		}
		if (!spawned) return;
		double rx = driving ? Mth.lerp(pt, mc.player.xo, mc.player.getX()) : x;
		double ry = driving ? Mth.lerp(pt, mc.player.yo, mc.player.getY()) : y;
		double rz = driving ? Mth.lerp(pt, mc.player.zo, mc.player.getZ()) : z;
		boolean first = driving && mc.options.getCameraType().isFirstPerson();
		CarModels.draw(pose, buf, car.index, rx, ry, rz, Mth.rotLerp(pt, headingO, heading), Mth.lerp(pt, spinO, spin), Mth.lerp(pt, steerO, steer), col, first);
	}

	/** side view in the menu tile, from the same stations as the 3D car */
	private static void paintPreview(net.minecraft.client.gui.GuiGraphicsExtractor g, int i, int cx, int cy, boolean selected) {
		if (INSTANCE != null) CarModels.preview(g, i, cx, cy, INSTANCE.paint.rgb(255, 0));
	}
}
