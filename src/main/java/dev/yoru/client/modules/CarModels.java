package dev.yoru.client.modules;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.render.Draw3D;
import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Original car designs for Garage. Bodies are lofted surfaces (stations along the car, each a rounded cross-section) so the
 * hood, windshield, roof and fenders are real sloped, curved surfaces with smooth lighting, not stacked boxes; details
 * (lights, grille, bumpers, interior, wheel arches, door seams, rims with spokes) sit on top.
 * Local car space: x right, y up, z forward.
 */
final class CarModels {
	private CarModels() {}

	static final String[] NAMES = {"Roadster", "Hatch", "Pickup", "Buggy", "Super", "GT", "Sedan", "SUV"};
	/** top speed relative to the Garage "Top speed" setting */
	static final double[] SPEED = {1.0, 0.85, 0.8, 0.9, 1.25, 1.1, 0.95, 0.85};

	static final int BODY = 0, DARK = 1, HEAD = 2, TAIL = 3, CHROME = 4, TRIM = 5, PLATE = 6, SEAT = 7, LEATHER = 8;

	record Part(double x0, double y0, double z0, double x1, double y1, double z1, int kind) {}

	/**
	 * body / cab stations: {z, yBottom, yTop, halfWidth, halfWidthAtTop[, topIsGlass]}; wheels: {x, y, z, radius, width};
	 * doors: z of the door seams (front edge first); sill / belt: where the seams start and end.
	 */
	record Spec(double[][] body, double[][] cab, double[][] wheels, Part[] parts, double sill, double belt, double[] doors, double mirrorZ, boolean sporty) {}

	private static Part p(double x0, double y0, double z0, double x1, double y1, double z1, int k) { return new Part(x0, y0, z0, x1, y1, z1, k); }

	/** part and its mirror image across the centre line (x0 < x1 given for the right side) */
	private static void pair(List<Part> l, double x0, double y0, double z0, double x1, double y1, double z1, int k) {
		l.add(p(x0, y0, z0, x1, y1, z1, k));
		l.add(p(-x1, y0, z0, -x0, y1, z1, k));
	}

	/** seats, dashboard, wheel and console, so the windows show a cabin */
	private static void interior(List<Part> l, double belt, double zSeat, double zBench, double zDash, double halfW, int kind) { interior(l, belt, zSeat, zBench, zDash, halfW, kind, 0.66); }

	private static void interior(List<Part> l, double belt, double zSeat, double zBench, double zDash, double halfW, int kind, double backH) {
		pair(l, 0.14, belt, zSeat - 0.25, 0.6, belt + 0.16, zSeat + 0.25, kind);
		pair(l, 0.14, belt + 0.1, zSeat - 0.38, 0.6, belt + backH, zSeat - 0.24, kind);
		if (!Double.isNaN(zBench)) {
			l.add(p(-0.64, belt, zBench - 0.25, 0.64, belt + 0.16, zBench + 0.25, kind));
			l.add(p(-0.64, belt + 0.1, zBench - 0.38, 0.64, belt + 0.62, zBench - 0.24, kind));
		}
		l.add(p(-halfW + 0.06, belt, zDash, halfW - 0.06, belt + 0.26, zDash + 0.3, DARK));
		l.add(p(-0.54, belt + 0.2, zDash - 0.2, -0.22, belt + 0.27, zDash - 0.1, DARK));
		l.add(p(-0.1, belt, zSeat - 0.3, 0.1, belt + 0.14, zDash, DARK));
	}

	static final Spec[] SPECS = new Spec[8];
	static {
		// ---- Roadster: open two-seater
		{
			List<Part> l = new ArrayList<>();
			interior(l, 0.64, -0.35, Double.NaN, 0.22, 0.84, SEAT, 0.4);
			pair(l, 0.85, 0.63, -0.75, 0.91, 0.72, 0.34, TRIM);
			pair(l, 0.44, 0.5, 1.6, 0.8, 0.64, 1.86, HEAD);
			pair(l, 0.4, 0.5, -2.0, 0.8, 0.62, -1.9, TAIL);
			pair(l, 0.46, 0.22, -2.04, 0.58, 0.3, -1.9, CHROME);
			l.add(p(-0.32, 0.3, 1.96, 0.32, 0.44, 2.04, DARK));
			l.add(p(-0.85, 0.2, 1.96, 0.85, 0.27, 2.06, CHROME));
			l.add(p(-0.22, 0.4, -2.0, 0.22, 0.5, -1.96, PLATE));
			l.add(p(-0.06, 0.7, 0.5, 0.06, 0.76, 1.7, TRIM));
			SPECS[0] = new Spec(
				new double[][] {{-1.95, .26, .52, .76, .66}, {-1.6, .22, .78, .88, .74}, {-1.0, .2, .82, .92, .78}, {-0.6, .2, .64, .92, .84}, {0.3, .2, .64, .92, .84}, {0.55, .2, .78, .92, .8}, {1.2, .2, .74, .9, .74}, {1.8, .22, .58, .84, .66}, {2.0, .3, .44, .72, .6}},
				new double[][] {{0.3, .62, .68, .84, .84, 0}, {0.62, .62, 1.04, .78, .72, 1}},
				new double[][] {{0.86, .36, 1.2, .36, .26}, {0.88, .36, -1.25, .36, .28}}, l.toArray(new Part[0]), .3, .64, new double[] {0.2, -0.7}, 0.4, true);
		}
		// ---- Hatchback
		{
			List<Part> l = new ArrayList<>();
			interior(l, 0.88, -0.3, -1.05, 0.5, 0.86, SEAT);
			pair(l, 0.44, 0.58, 1.58, 0.8, 0.74, 1.8, HEAD);
			pair(l, 0.5, 0.66, -1.9, 0.82, 0.82, -1.82, TAIL);
			l.add(p(-0.34, 0.4, 1.78, 0.34, 0.6, 1.86, DARK));
			l.add(p(-0.9, 0.28, 1.74, 0.9, 0.38, 1.88, CHROME));
			l.add(p(-0.9, 0.28, -1.9, 0.9, 0.38, -1.78, CHROME));
			l.add(p(-0.24, 0.44, -1.88, 0.24, 0.54, -1.84, PLATE));
			SPECS[1] = new Spec(
				new double[][] {{-1.85, .3, .78, .8, .74}, {-1.6, .26, .92, .88, .8}, {-0.9, .24, .9, .92, .84}, {0.6, .24, .88, .92, .84}, {1.2, .24, .84, .9, .8}, {1.7, .26, .7, .84, .72}, {1.85, .32, .55, .76, .66}},
				new double[][] {{-1.6, .86, .95, .86, .76, 0}, {-1.05, .86, 1.5, .88, .74, 1}, {0.05, .86, 1.52, .88, .74, 0}, {0.85, .86, .92, .88, .8, 1}},
				new double[][] {{0.86, .34, 1.1, .34, .24}, {0.86, .34, -1.1, .34, .24}}, l.toArray(new Part[0]), .34, .88, new double[] {0.6, -0.2, -0.95}, 0.7, false);
		}
		// ---- Pickup
		{
			List<Part> l = new ArrayList<>();
			interior(l, 0.98, 0.5, Double.NaN, 1.0, 0.9, SEAT);
			pair(l, 0.82, 0.78, -2.02, 0.96, 1.1, -0.05, BODY);       // bed walls
			l.add(p(-0.96, 0.78, -2.16, 0.96, 1.1, -2.02, BODY));   // tailgate
			l.add(p(-0.82, 0.78, -2.02, 0.82, 0.84, -0.05, DARK));  // bed liner
			pair(l, 0.5, 0.62, 1.95, 0.88, 0.86, 2.06, HEAD);
			pair(l, 0.5, 0.78, -2.2, 0.92, 0.94, -2.14, TAIL);
			l.add(p(-0.5, 0.56, 2.0, 0.5, 0.92, 2.08, DARK));
			l.add(p(-0.44, 0.6, 2.06, 0.44, 0.88, 2.1, CHROME));
			l.add(p(-0.98, 0.34, 1.98, 0.98, 0.48, 2.14, CHROME));
			l.add(p(-0.98, 0.3, -2.2, 0.98, 0.44, -2.1, CHROME));
			SPECS[2] = new Spec(
				new double[][] {{-2.15, .42, .8, .9, .86}, {-1.0, .4, .8, .96, .92}, {0.0, .4, .98, .98, .92}, {0.4, .4, 1.02, .98, .92}, {1.3, .4, .98, .96, .88}, {1.85, .4, .85, .9, .8}, {2.05, .45, .66, .82, .72}},
				new double[][] {{0.0, .98, 1.0, .94, .88, 0}, {0.15, .98, 1.62, .94, .84, 1}, {0.95, .98, 1.64, .94, .84, 0}, {1.45, .98, 1.02, .94, .88, 1}},
				new double[][] {{0.94, .44, 1.35, .44, .3}, {0.94, .44, -1.35, .44, .3}}, l.toArray(new Part[0]), .45, .98, new double[] {1.1, 0.5, 0.05}, 1.3, false);
		}
		// ---- Buggy: open frame with a roll cage
		{
			List<Part> l = new ArrayList<>();
			interior(l, 0.62, -0.2, Double.NaN, 0.25, 0.7, SEAT, 0.4);
			pair(l, 0.6, 0.62, 0.7, 0.68, 1.55, 0.78, CHROME);
			pair(l, 0.6, 0.62, -0.95, 0.68, 1.55, -0.87, CHROME);
			pair(l, 0.6, 1.5, -0.95, 0.68, 1.58, 0.78, TRIM);
			l.add(p(-0.68, 1.5, -0.95, 0.68, 1.58, -0.87, TRIM));
			l.add(p(-0.68, 1.5, 0.7, 0.68, 1.58, 0.78, TRIM));
			pair(l, 0.62, 0.62, 0.7, 0.68, 0.95, 0.78, CHROME);
			pair(l, 0.34, 0.5, 1.45, 0.64, 0.68, 1.56, HEAD);
			pair(l, 0.2, 0.5, -1.56, 0.5, 0.64, -1.5, TAIL);
			l.add(p(-0.6, 0.38, 1.5, 0.6, 0.46, 1.64, CHROME));
			pair(l, 0.3, 0.93, 0.5, 0.8, 0.99, 1.6, BODY);   // mudguards over the wheels
			pair(l, 0.3, 0.97, -1.6, 0.8, 1.03, -0.5, BODY);
			l.add(p(-0.3, 0.6, -1.7, 0.3, 0.7, -1.5, DARK));
			SPECS[3] = new Spec(
				new double[][] {{-1.5, .42, .6, .62, .56}, {-1.0, .4, .7, .7, .62}, {0.2, .4, .6, .72, .64}, {1.0, .4, .7, .7, .6}, {1.6, .42, .56, .58, .5}},
				null,
				new double[][] {{0.96, .44, 1.05, .44, .36}, {0.98, .46, -1.05, .46, .4}}, l.toArray(new Part[0]), .42, .6, new double[0], 0, false);
		}
		// ---- Super: low wedge supercar with wing
		{
			List<Part> l = new ArrayList<>();
			interior(l, 0.66, -0.15, Double.NaN, 0.55, 0.8, SEAT);
			pair(l, 0.98, 0.3, -0.95, 1.02, 0.52, -0.3, DARK);                 // side intakes
			pair(l, 0.98, 0.3, 0.3, 1.02, 0.46, 0.85, DARK);
			pair(l, 0.5, 0.42, 1.92, 0.88, 0.5, 2.05, HEAD);                    // slim headlights
			l.add(p(-0.86, 0.6, -2.18, 0.86, 0.68, -2.1, TAIL));               // light bar
			l.add(p(-0.95, 0.12, 1.85, 0.95, 0.2, 2.22, DARK));                // splitter
			pair(l, 0.5, 0.78, -2.0, 0.6, 1.04, -1.9, DARK);                    // wing posts
			l.add(p(-1.0, 1.02, -2.24, 1.0, 1.1, -1.72, TRIM));                // wing
			pair(l, 0.95, 1.0, -2.24, 1.02, 1.16, -1.72, TRIM);                // end plates
			pair(l, 0.3, 0.3, -2.22, 0.5, 0.42, -2.1, CHROME);                 // twin exhausts
			l.add(p(-0.3, 0.3, 2.08, 0.3, 0.42, 2.18, DARK));
			l.add(p(-0.22, 0.42, -2.2, 0.22, 0.52, -2.14, PLATE));
			SPECS[4] = new Spec(
				new double[][] {{-2.15, .24, .66, .86, .76}, {-1.85, .2, .8, .94, .8}, {-1.0, .18, .84, .98, .78}, {-0.2, .18, .72, .98, .84}, {0.7, .18, .6, .96, .86}, {1.5, .18, .5, .9, .78}, {2.0, .2, .4, .8, .66}, {2.15, .22, .34, .7, .58}},
				new double[][] {{-0.95, .6, .8, .84, .62, 0}, {-0.5, .6, 1.04, .84, .56, 1}, {0.25, .6, 1.06, .84, .56, 0}, {0.95, .6, .64, .88, .66, 1}},
				new double[][] {{0.96, .38, 1.35, .38, .32}, {0.98, .4, -1.3, .4, .38}}, l.toArray(new Part[0]), .26, .62, new double[] {0.55, -0.4}, 0.7, true);
		}
		// ---- GT: long-hood sports coupe
		{
			List<Part> l = new ArrayList<>();
			interior(l, 0.84, -0.3, Double.NaN, 0.45, 0.84, SEAT);
			pair(l, 0.44, 0.52, 1.95, 0.8, 0.66, 2.04, HEAD);
			pair(l, 0.44, 0.6, -2.1, 0.82, 0.72, -2.0, TAIL);
			l.add(p(-0.4, 0.36, 2.02, 0.4, 0.5, 2.1, DARK));
			l.add(p(-0.88, 0.22, 1.98, 0.88, 0.3, 2.12, DARK));
			l.add(p(-0.88, 0.24, -2.14, 0.88, 0.34, -2.04, DARK));
			pair(l, 0.5, 0.28, -2.16, 0.64, 0.38, -2.04, CHROME);
			l.add(p(-0.1, 0.8, 0.3, 0.1, 0.83, 2.0, TRIM));                    // racing stripe
			l.add(p(-0.1, 1.3, -1.0, 0.1, 1.33, 0.3, TRIM));
			l.add(p(-0.22, 0.44, -2.1, 0.22, 0.54, -2.06, PLATE));
			SPECS[5] = new Spec(
				new double[][] {{-2.1, .3, .78, .84, .76}, {-1.7, .26, .9, .9, .82}, {-0.8, .24, .88, .94, .86}, {0.6, .24, .82, .94, .86}, {1.4, .24, .78, .9, .8}, {1.95, .26, .62, .82, .7}, {2.1, .3, .5, .74, .64}},
				new double[][] {{-1.0, .84, .9, .86, .72, 0}, {-0.4, .84, 1.3, .86, .66, 1}, {0.2, .84, 1.32, .86, .66, 0}, {0.85, .8, .86, .9, .76, 1}},
				new double[][] {{0.92, .37, 1.3, .37, .3}, {0.94, .38, -1.25, .38, .34}}, l.toArray(new Part[0]), .3, .84, new double[] {0.55, -0.35}, 0.7, true);
		}
		// ---- Sedan: luxury saloon
		{
			List<Part> l = new ArrayList<>();
			interior(l, 0.95, -0.2, -0.95, 0.55, 0.9, LEATHER);
			pair(l, 0.45, 0.58, 2.3, 0.88, 0.76, 2.4, HEAD);
			pair(l, 0.45, 0.78, 2.32, 0.5, 0.82, 2.4, CHROME);                  // light accent
			l.add(p(-0.44, 0.5, 2.38, 0.44, 0.78, 2.46, DARK));                // grille
			l.add(p(-0.48, 0.48, 2.42, 0.48, 0.5, 2.48, CHROME));
			l.add(p(-0.48, 0.78, 2.42, 0.48, 0.8, 2.48, CHROME));
			pair(l, 0.46, 0.66, -2.5, 0.92, 0.78, -2.4, TAIL);
			l.add(p(-0.46, 0.7, -2.5, 0.46, 0.74, -2.4, TAIL));
			l.add(p(-0.96, 0.24, 2.36, 0.96, 0.36, 2.52, CHROME));
			l.add(p(-0.96, 0.24, -2.52, 0.96, 0.36, -2.36, CHROME));
			pair(l, 0.93, 0.6, -2.0, 0.97, 0.65, 2.0, CHROME);                  // chrome beltline strip
			pair(l, 0.5, 0.26, -2.52, 0.66, 0.36, -2.4, CHROME);
			l.add(p(-0.24, 0.5, -2.46, 0.24, 0.6, -2.42, PLATE));
			l.add(p(-0.24, 0.3, 2.46, 0.24, 0.4, 2.5, PLATE));
			SPECS[6] = new Spec(
				new double[][] {{-2.45, .34, .92, .88, .82}, {-2.2, .3, 1.0, .92, .86}, {-1.4, .28, .98, .96, .9}, {1.0, .28, .92, .96, .9}, {1.8, .28, .9, .94, .86}, {2.3, .3, .74, .88, .78}, {2.45, .34, .6, .8, .7}},
				new double[][] {{-1.5, .95, 1.0, .88, .78, 0}, {-1.1, .95, 1.52, .9, .72, 1}, {-0.1, .95, 1.56, .9, .72, 0}, {0.95, .92, .98, .92, .8, 1}},
				new double[][] {{0.94, .38, 1.6, .38, .28}, {0.94, .38, -1.5, .38, .28}}, l.toArray(new Part[0]), .36, .95, new double[] {0.7, -0.3, -1.25}, 0.85, false);
		}
		// ---- SUV: luxury SUV
		{
			List<Part> l = new ArrayList<>();
			interior(l, 1.18, 0.0, -0.95, 0.85, 0.96, LEATHER);
			l.add(p(-0.5, 1.5, -1.8, 0.5, 1.58, -0.2, DARK));
			pair(l, 0.5, 0.82, 2.22, 0.96, 1.02, 2.34, HEAD);
			pair(l, 0.5, 0.74, 2.3, 0.52, 1.04, 2.38, CHROME);
			l.add(p(-0.52, 0.66, 2.32, 0.52, 1.04, 2.4, DARK));                // big grille
			for (int i = 0; i < 4; i++) l.add(p(-0.52, 0.72 + i * 0.09, 2.38, 0.52, 0.75 + i * 0.09, 2.42, CHROME));
			pair(l, 0.5, 0.92, -2.42, 0.96, 1.1, -2.32, TAIL);
			l.add(p(-0.5, 0.96, -2.42, 0.5, 1.02, -2.32, TAIL));
			l.add(p(-0.98, 0.3, 2.3, 0.98, 0.5, 2.46, CHROME));
			l.add(p(-0.98, 0.3, -2.46, 0.98, 0.5, -2.3, CHROME));
			pair(l, 1.02, 0.38, -1.3, 1.08, 0.48, 1.1, DARK);                   // running boards
			pair(l, 0.82, 1.86, -2.0, 0.9, 1.93, 0.85, CHROME);                 // roof rails
			l.add(p(-0.26, 0.56, -2.44, 0.26, 0.66, -2.4, PLATE));
			SPECS[7] = new Spec(
				new double[][] {{-2.35, .42, 1.15, .98, .94}, {-2.2, .36, 1.22, 1.0, .96}, {-1.0, .34, 1.2, 1.02, .98}, {1.0, .34, 1.18, 1.02, .98}, {1.9, .34, 1.14, 1.0, .94}, {2.3, .36, .95, .94, .86}, {2.38, .4, .8, .88, .8}},
				new double[][] {{-2.2, 1.18, 1.3, .98, .92, 0}, {-2.1, 1.18, 1.82, .98, .88, 1}, {0.4, 1.18, 1.86, .98, .88, 0}, {1.2, 1.15, 1.22, 1.0, .94, 1}},
				new double[][] {{1.0, .48, 1.5, .48, .34}, {1.0, .48, -1.45, .48, .34}}, l.toArray(new Part[0]), .42, 1.18, new double[] {1.1, 0.2, -0.85}, 1.2, false);
		}
	}

	static {
		for (int i = 0; i < SPECS.length; i++) {
			Spec o = SPECS[i];
			SPECS[i] = new Spec(smooth(o.body), smooth(o.cab), o.wheels, o.parts, o.sill, o.belt, o.doors, o.mirrorZ, o.sporty);
		}
	}

	/** 4x more stations along the car: monotone cubic curves through the hand-placed ones, so hood, roof and fenders are curves, not facets */
	private static double[][] smooth(double[][] st) {
		if (st == null) return null;
		int n = st.length, cols = st[0].length, sub = 4;
		double[][] m = new double[5][n];
		for (int c = 1; c <= 4; c++) {
			double[] d = new double[n - 1];
			for (int k = 0; k < n - 1; k++) d[k] = (st[k + 1][c] - st[k][c]) / (st[k + 1][0] - st[k][0]);
			m[c][0] = d[0]; m[c][n - 1] = d[n - 2];
			for (int k = 1; k < n - 1; k++) m[c][k] = d[k - 1] * d[k] <= 0 ? 0 : (d[k - 1] + d[k]) / 2;
			for (int k = 0; k < n - 1; k++) {
				if (d[k] == 0) { m[c][k] = 0; m[c][k + 1] = 0; continue; }
				double a = m[c][k] / d[k], b = m[c][k + 1] / d[k], h = a * a + b * b;
				if (h > 9) { double t = 3 / Math.sqrt(h); m[c][k] = t * a * d[k]; m[c][k + 1] = t * b * d[k]; }
			}
		}
		double[][] out = new double[(n - 1) * sub + 1][];
		for (int k = 0; k < n - 1; k++) {
			double h = st[k + 1][0] - st[k][0];
			for (int q = 0; q < sub; q++) {
				double t = (double) q / sub, t2 = t * t, t3 = t2 * t;
				double[] row = new double[cols];
				row[0] = st[k][0] + h * t;
				for (int c = 1; c <= 4; c++)
					row[c] = (2 * t3 - 3 * t2 + 1) * st[k][c] + (t3 - 2 * t2 + t) * h * m[c][k] + (-2 * t3 + 3 * t2) * st[k + 1][c] + (t3 - t2) * h * m[c][k + 1];
				if (cols > 5) row[5] = q == 0 ? st[k][5] : st[k + 1][5]; // glass flag belongs to the segment on the row's left
				out[k * sub + q] = row;
			}
		}
		out[out.length - 1] = st[n - 1].clone();
		return out;
	}

	// ---------------------------------------------------------------- drawing state (render thread only)

	private static double bx, by, bz, sinH, cosH;
	private static int paintC;

	private static final int RING = 10;
	private static final double LX = -0.42, LY = 0.80, LZ = -0.42; // sun direction (world), roughly normalised

	private static double wx(double lx, double lz) { return bx + lx * -cosH + lz * -sinH; }
	private static double wz(double lx, double lz) { return bz + lx * -sinH + lz * cosH; }

	/** colour times light for a local-space normal */
	private static int lit(int c, double nx, double ny, double nz) {
		double wnx = nx * -cosH + nz * -sinH, wnz = nx * -sinH + nz * cosH;
		double d = Math.max(0, wnx * LX + ny * LY + wnz * LZ);
		double f = 0.38 + 0.62 * d + 0.12 * Math.max(0, ny) + 0.05 * (1 - Math.abs(ny)); // ambient + sun + sky + soft side fill
		int a = c >>> 24;
		int r = (int) Math.min(255, ((c >> 16) & 255) * f), g = (int) Math.min(255, ((c >> 8) & 255) * f), b = (int) Math.min(255, (c & 255) * f);
		return a << 24 | r << 16 | g << 8 | b;
	}

	// ---- body pose from the suspension (set by Garage before each draw, render thread only)
	private static boolean rot = true;          // false while drawing things that stay on the road (tyres, contact patches)
	private static double heaveY, cP = 1, sP, cR = 1, sR;
	private static double[] wRel;               // road height under each wheel relative to the car origin; null = flat
	private static final double[] T3 = new double[3];

	/** pitch (nose up +) and roll (right side up +) in radians, heave in blocks, road height under FL, FR, RL, RR */
	static void setBody(double pitch, double roll, double heave, double[] wheelRel) {
		cP = Math.cos(pitch); sP = Math.sin(pitch); cR = Math.cos(roll); sR = Math.sin(roll); heaveY = heave; wRel = wheelRel;
	}

	/** world point -> world point after the body's roll, pitch and heave about the car origin (on the road) */
	private static void tf(double x, double y, double z, double[] o) {
		double dx = x - bx, dy = y - by, dz = z - bz;
		double lx = dx * -cosH + dz * -sinH, lz = dx * -sinH + dz * cosH;
		double lx2 = lx * cR - dy * sR, ly2 = lx * sR + dy * cR;
		double ly3 = ly2 * cP + lz * sP, lz3 = -ly2 * sP + lz * cP;
		o[0] = bx + lx2 * -cosH + lz3 * -sinH; o[1] = by + ly3 + heaveY; o[2] = bz + lx2 * -sinH + lz3 * cosH;
	}

	private static void q(PoseStack.Pose pose, VertexConsumer buf, double x0, double y0, double z0, int c0, double x1, double y1, double z1, int c1,
			double x2, double y2, double z2, int c2, double x3, double y3, double z3, int c3) {
		if (rot && (sP != 0 || sR != 0 || heaveY != 0)) {
			tf(x0, y0, z0, T3); x0 = T3[0]; y0 = T3[1]; z0 = T3[2];
			tf(x1, y1, z1, T3); x1 = T3[0]; y1 = T3[1]; z1 = T3[2];
			tf(x2, y2, z2, T3); x2 = T3[0]; y2 = T3[1]; z2 = T3[2];
			tf(x3, y3, z3, T3); x3 = T3[0]; y3 = T3[1]; z3 = T3[2];
		}
		Draw3D.quad(pose, buf, x0, y0, z0, c0, x1, y1, z1, c1, x2, y2, z2, c2, x3, y3, z3, c3);
	}

	/** wheel centre (local x, z, radius) of wheel i: 0 front-left, 1 front-right, 2 rear-left, 3 rear-right. Left is local -x. */
	static double[] wheelPos(int model, int i) {
		Spec s = SPECS[model];
		double[] w = s.wheels[i >> 1];
		double side = (i & 1) == 0 ? -1 : 1;
		return new double[] {side * (bodyW(s.body, w[2]) + 0.012 - w[4] / 2), w[2], w[3]};
	}

	static double worldX(double px, double headingDeg, double lx, double lz) { double h = Math.toRadians(headingDeg); return px + lx * -Math.cos(h) + lz * -Math.sin(h); }
	static double worldZ(double pz, double headingDeg, double lx, double lz) { double h = Math.toRadians(headingDeg); return pz + lx * -Math.sin(h) + lz * Math.cos(h); }

	private static void bar(PoseStack.Pose pose, VertexConsumer buf, double[] a, double[] b, double th, int col) {
		double ex = -cosH * th, ez = -sinH * th;
		q(pose, buf, a[0], a[1] - th, a[2], col, a[0], a[1] + th, a[2], col, b[0], b[1] + th, b[2], col, b[0], b[1] - th, b[2], col);
		q(pose, buf, a[0] - ex, a[1], a[2] - ez, col, a[0] + ex, a[1], a[2] + ez, col, b[0] + ex, b[1], b[2] + ez, col, b[0] - ex, b[1], b[2] - ez, col);
	}

	/** lower arm, damper and coil spring between the body (follows pitch/roll) and the wheel hub (follows the road); only shows when a wheel droops */
	private static void susp(PoseStack.Pose pose, VertexConsumer buf, Spec s, int side, double wxc, double cz, double hw, double yc) {
		double[] body = new double[3], hub = {wx(wxc - side * (hw + 0.02), cz), yc + 0.0, wz(wxc - side * (hw + 0.02), cz)};
		tf(wx(side * 0.32, cz), by + 0.27, wz(side * 0.32, cz), body);
		boolean r = rot; rot = false;
		bar(pose, buf, body, hub, 0.025, 0xFF2A2C33);
		double[] top = new double[3], bot = {hub[0], yc + 0.12, hub[2]};
		tf(wx(wxc - side * (hw + 0.12), cz), by + s.belt - 0.14, wz(wxc - side * (hw + 0.12), cz), top);
		double ex = -cosH * 0.05, ez = -sinH * 0.05;
		int spring = s.sporty ? 0xFFD4242B : 0xFFE0B020;
		double[] prev = bot;
		for (int k = 1; k <= 7; k++) {
			double u = k / 7.0, sg = (k & 1) == 0 ? 1 : -1;
			double[] nx = {bot[0] + (top[0] - bot[0]) * u + ex * sg, bot[1] + (top[1] - bot[1]) * u, bot[2] + (top[2] - bot[2]) * u + ez * sg};
			bar(pose, buf, prev, nx, 0.012, spring);
			prev = nx;
		}
		double[] mid = {bot[0] + (top[0] - bot[0]) * 0.55, bot[1] + (top[1] - bot[1]) * 0.55, bot[2] + (top[2] - bot[2]) * 0.55};
		bar(pose, buf, bot, mid, 0.02, 0xFF9AA0AE);
		bar(pose, buf, mid, top, 0.03, 0xFF2A2C33);
		rot = r;
	}

	private static boolean emis; // lamps: drawn at full brightness, ignoring the sun

	private static int mix(int a, int b, double t) {
		t = Math.max(0, Math.min(0.85, t));
		int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t), g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t), bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
		return (a >>> 24) << 24 | r << 16 | g << 8 | bl;
	}

	/** clear-coat paint: sun lighting + a sky reflection on upward faces + a sharp highlight + a little metallic flake per panel */
	private static int gloss(int base, double nx, double ny, double nz, int k, int i) {
		int c = lit(base, nx, ny, nz);
		double wnx = nx * -cosH + nz * -sinH, wnz = nx * -sinH + nz * cosH;
		double spec = Math.pow(Math.max(0, wnx * -0.25 + ny * 0.93 + wnz * -0.25), 18) * 0.55;
		c = mix(c, 0xFFEAF3FF, spec + Math.max(0, ny) * 0.10);
		return c;
	}

	private static int colour(int kind) {
		return switch (kind) {
			case BODY -> paintC;
			case TRIM -> scale(paintC, 1.3f);
			case DARK -> 0xFF1C1D23;
			case HEAD -> 0xFFFFF3C4;
			case TAIL -> 0xFFD4242B;
			case PLATE -> 0xFFEDEDE6;
			case SEAT -> 0xFF2A2624;
			case LEATHER -> 0xFFB48B5E;
			default -> 0xFFC2C6D0; // chrome
		};
	}

	private static int scale(int c, float f) {
		int a = c >>> 24;
		return a << 24 | Math.min(255, (int) (((c >> 16) & 255) * f)) << 16 | Math.min(255, (int) (((c >> 8) & 255) * f)) << 8 | Math.min(255, (int) ((c & 255) * f));
	}

	static void draw(PoseStack.Pose pose, VertexConsumer buf, int model, double px, double py, double pz, float headingDeg, float spinDeg, float steerDeg, int paint, boolean firstPerson) {
		Spec s = SPECS[model];
		bx = px; by = py; bz = pz;
		double h = Math.toRadians(headingDeg);
		sinH = Math.sin(h); cosH = Math.cos(h);
		paintC = paint;
		rot = true;
		shadow(pose, buf, s);
		if (s.sporty) underglow(pose, buf, s);
		loft(pose, buf, s.body, false);
		if (s.cab != null && !firstPerson) loft(pose, buf, s.cab, true);
		seams(pose, buf, s);
		for (Part pt : s.parts) {
			if (firstPerson && pt.y1 > 0.95 && pt.kind != SEAT && pt.kind != LEATHER) continue;
			emis = pt.kind == HEAD || pt.kind == TAIL;
			obox(pose, buf, pt.x0, pt.y0, pt.z0, pt.x1, pt.y1, pt.z1, colour(pt.kind));
			emis = false;
		}
		details(pose, buf, s);
		for (int wi = 0; wi < s.wheels.length; wi++) for (int side = -1; side <= 1; side += 2) {
			double[] w = s.wheels[wi];
			double hw = w[4] / 2, wxc = side * (bodyW(s.body, w[2]) + 0.012 - hw); // outer face flush with the side, the rest is inside the body
			double rel = wRel == null ? 0 : wRel[wi * 2 + (side < 0 ? 0 : 1)];
			double[] anchor = new double[3];
			tf(wx(wxc, w[2]), by + w[1], wz(wxc, w[2]), anchor);              // where the body holds this wheel
			double yc = Math.max(anchor[1] - 0.24, Math.min(anchor[1] + 0.07, by + rel + w[3])); // wheel rests on the road within its travel
			susp(pose, buf, s, side, wxc, w[2], hw, yc);
			wheel(pose, buf, side, wxc, yc - by, w[2], w[3], hw, spinDeg, w[2] > 0 ? steerDeg : 0, s, w[1]);
			rot = false; patch(pose, buf, wxc, w[2], hw, rel); rot = true;
		}
		if (s.cab != null && !firstPerson) glassPass(pose, buf, s);
		if (!firstPerson) lamps(pose, buf, s); // translucent, so after everything else
	}

	// ---------------------------------------------------------------- lofted surfaces

	private static double[][] ringX = new double[64][RING], ringY = new double[64][RING], ringNX = new double[64][RING], ringNY = new double[64][RING], ringNZ = new double[64][RING];

	private static void buildRings(double[][] st) {
		int n = st.length;
		for (int k = 0; k < n; k++) {
			double y0 = st[k][1], y1 = st[k][2], hh = y1 - y0, w = st[k][3], wt = st[k][4];
			double wb = w * 0.86, ws = wt + (w - wt) * 0.3;
			double[] xs = {-wb, wb, w, w, ws, wt, -wt, -ws, -w, -w};
			double[] ys = {y0, y0, y0 + 0.22 * hh, y0 + 0.62 * hh, y0 + 0.88 * hh, y1, y1, y0 + 0.88 * hh, y0 + 0.62 * hh, y0 + 0.22 * hh};
			double dz = st[Math.min(k + 1, n - 1)][0] - st[Math.max(k - 1, 0)][0];
			double slope = dz == 0 ? 0 : (st[Math.min(k + 1, n - 1)][2] - st[Math.max(k - 1, 0)][2]) / dz; // top surface rise per block
			for (int i = 0; i < RING; i++) {
				ringX[k][i] = xs[i]; ringY[k][i] = ys[i];
				int a = (i + RING - 1) % RING, b = (i + 1) % RING;
				double e1x = xs[i] - xs[a], e1y = ys[i] - ys[a], e2x = xs[b] - xs[i], e2y = ys[b] - ys[i];
				double n1l = Math.hypot(e1x, e1y), n2l = Math.hypot(e2x, e2y);
				double nx = (n1l == 0 ? 0 : e1y / n1l) + (n2l == 0 ? 0 : e2y / n2l), ny = (n1l == 0 ? 0 : -e1x / n1l) + (n2l == 0 ? 0 : -e2x / n2l);
				double l = Math.hypot(nx, ny);
				if (l == 0) { nx = 0; ny = 1; l = 1; }
				nx /= l; ny /= l;
				double nz = ny > 0 ? -slope * ny : 0; // a rising top faces forward-up: windshield shading
				double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
				ringNX[k][i] = nx / nl; ringNY[k][i] = ny / nl; ringNZ[k][i] = nz / nl;
			}
		}
	}

	private static void loft(PoseStack.Pose pose, VertexConsumer buf, double[][] st, boolean cab) {
		int n = st.length;
		buildRings(st);
		for (int k = 0; k < n - 1; k++) {
			for (int i = 0; i < RING; i++) {
				int j = (i + 1) % RING;
				int base;
				if (!cab) base = i == 0 ? 0xFF16171B : paintC;
				else {
					boolean top = i == 5;
					boolean glassSeg = (i == 2 || i == 3 || i == 7 || i == 8) || (top && st[k + 1][5] > 0.5);
					if (glassSeg) continue; // glass is drawn last, in its own pass
					base = paintC;
				}
				quadRing(pose, buf, k, i, j, st, base);
			}
		}
		if (!cab) {
			cap(pose, buf, st, 0, -1);
			cap(pose, buf, st, n - 1, 1);
		}
	}

	private static void quadRing(PoseStack.Pose pose, VertexConsumer buf, int k, int i, int j, double[][] st, int base) {
		int k2 = k + 1;
		double z1 = st[k][0], z2 = st[k2][0];
		boolean paint = base == paintC;
		int c1 = paint ? gloss(base, ringNX[k][i], ringNY[k][i], ringNZ[k][i], k, i) : lit(base, ringNX[k][i], ringNY[k][i], ringNZ[k][i]);
		int c2 = paint ? gloss(base, ringNX[k][j], ringNY[k][j], ringNZ[k][j], k, i) : lit(base, ringNX[k][j], ringNY[k][j], ringNZ[k][j]);
		int c3 = paint ? gloss(base, ringNX[k2][j], ringNY[k2][j], ringNZ[k2][j], k, i) : lit(base, ringNX[k2][j], ringNY[k2][j], ringNZ[k2][j]);
		int c4 = paint ? gloss(base, ringNX[k2][i], ringNY[k2][i], ringNZ[k2][i], k, i) : lit(base, ringNX[k2][i], ringNY[k2][i], ringNZ[k2][i]);
		q(pose, buf,
			wx(ringX[k][i], z1), by + ringY[k][i], wz(ringX[k][i], z1), c1,
			wx(ringX[k][j], z1), by + ringY[k][j], wz(ringX[k][j], z1), c2,
			wx(ringX[k2][j], z2), by + ringY[k2][j], wz(ringX[k2][j], z2), c3,
			wx(ringX[k2][i], z2), by + ringY[k2][i], wz(ringX[k2][i], z2), c4);
	}

	private static void cap(PoseStack.Pose pose, VertexConsumer buf, double[][] st, int k, int dir) {
		double z = st[k][0], cy = 0;
		for (int i = 0; i < RING; i++) cy += ringY[k][i];
		cy /= RING;
		int c = lit(paintC, 0, 0, dir);
		double cwx = wx(0, z), cwz = wz(0, z);
		for (int i = 0; i < RING; i++) {
			int j = (i + 1) % RING;
			q(pose, buf, cwx, by + cy, cwz, c, wx(ringX[k][i], z), by + ringY[k][i], wz(ringX[k][i], z), c, wx(ringX[k][j], z), by + ringY[k][j], wz(ringX[k][j], z), c, cwx, by + cy, cwz, c);
		}
	}

	/** windows: after everything else so the interior shows through */
	private static void glassPass(PoseStack.Pose pose, VertexConsumer buf, Spec s) {
		double[][] st = s.cab;
		buildRings(st);
		for (int k = 0; k < st.length - 1; k++) {
			for (int i : new int[] {2, 3, 5, 7, 8}) {
				if (i == 5 && st[k + 1][5] < 0.5) continue;
				quadRing(pose, buf, k, i, (i + 1) % RING, st, 0x9E2E4357);
			}
		}
	}

	// ---------------------------------------------------------------- boxes, details, wheels

	private static void obox(PoseStack.Pose pose, VertexConsumer buf, double x0, double y0, double z0, double x1, double y1, double z1, int c) {
		double[][] v = new double[8][3];
		for (int i = 0; i < 8; i++) {
			double lx = (i & 1) == 0 ? x0 : x1, ly = (i & 2) == 0 ? y0 : y1, lz = (i & 4) == 0 ? z0 : z1;
			v[i][0] = wx(lx, lz); v[i][1] = by + ly; v[i][2] = wz(lx, lz);
		}
		face(pose, buf, v, 2, 3, 7, 6, L(c, 0, 1, 0));
		face(pose, buf, v, 0, 1, 5, 4, L(c, 0, -1, 0));
		face(pose, buf, v, 4, 5, 7, 6, L(c, 0, 0, 1));
		face(pose, buf, v, 0, 1, 3, 2, L(c, 0, 0, -1));
		face(pose, buf, v, 1, 5, 7, 3, L(c, 1, 0, 0));
		face(pose, buf, v, 0, 4, 6, 2, L(c, -1, 0, 0));
	}

	private static int L(int c, double nx, double ny, double nz) { return emis ? c : lit(c, nx, ny, nz); }

	private static void face(PoseStack.Pose pose, VertexConsumer buf, double[][] v, int a, int b, int c, int d, int col) {
		q(pose, buf, v[a][0], v[a][1], v[a][2], col, v[b][0], v[b][1], v[b][2], col, v[c][0], v[c][1], v[c][2], col, v[d][0], v[d][1], v[d][2], col);
	}

	/** half width of the body at z (station interpolation) */
	private static double bodyW(double[][] st, double z) {
		if (z <= st[0][0]) return st[0][3];
		for (int k = 0; k < st.length - 1; k++)
			if (z <= st[k + 1][0]) return st[k][3] + (st[k + 1][3] - st[k][3]) * (z - st[k][0]) / (st[k + 1][0] - st[k][0]);
		return st[st.length - 1][3];
	}

	private static void flatQuad(PoseStack.Pose pose, VertexConsumer buf, double x, double y0, double z0, double y1, double z1, double y2, double z2, double y3, double z3, int c) {
		q(pose, buf, wx(x, z0), by + y0, wz(x, z0), c, wx(x, z1), by + y1, wz(x, z1), c, wx(x, z2), by + y2, wz(x, z2), c, wx(x, z3), by + y3, wz(x, z3), c);
	}

	/** door seams, handles, mirrors */
	private static void details(PoseStack.Pose pose, VertexConsumer buf, Spec s) {
		if (s.doors.length == 0) return;
		int seam = 0xFF0B0B0E, handle = 0xFFC2C6D0;
		for (int side = -1; side <= 1; side += 2) {
			double zf = s.doors[0], zr = s.doors[s.doors.length - 1];
			double xf = side * (bodyW(s.body, zf) + 0.006), xr = side * (bodyW(s.body, zr) + 0.006);
			for (double dz : s.doors) {
				double x = side * (bodyW(s.body, dz) + 0.006), t = 0.012;
				flatQuad(pose, buf, x, s.sill, dz - t, s.belt, dz - t, s.belt, dz + t, s.sill, dz + t, seam);
			}
			double xm = side * (bodyW(s.body, (zf + zr) / 2) + 0.006);
			double xb = side * (Math.max(bodyW(s.body, zf), Math.max(bodyW(s.body, zr), bodyW(s.body, (zf + zr) / 2))) + 0.01);
			flatQuad(pose, buf, xb, s.belt - 0.03, zr, s.belt + 0.01, zr, s.belt + 0.01, zf, s.belt - 0.03, zf, 0xFFD6DAE4); // chrome window line
			flatQuad(pose, buf, xm, s.sill, zr, s.sill + 0.014, zr, s.sill + 0.014, zf, s.sill, zf, seam); // sill line
			if (s.doors.length > 2) {
				double zh = (s.doors[1] + s.doors[2]) / 2;
				double xh = side * (bodyW(s.body, zh) + 0.006);
				flatQuad(pose, buf, xh, s.belt - 0.12, zh - 0.1, s.belt - 0.09, zh - 0.1, s.belt - 0.09, zh + 0.1, s.belt - 0.12, zh + 0.1, handle);
			}
			double zh1 = (s.doors[0] + s.doors[1]) / 2 - 0.2, xh1 = side * (bodyW(s.body, zh1) + 0.006);
			flatQuad(pose, buf, xh1, s.belt - 0.12, zh1 - 0.1, s.belt - 0.09, zh1 - 0.1, s.belt - 0.09, zh1 + 0.1, s.belt - 0.12, zh1 + 0.1, handle);
			if (s.mirrorZ != 0) {
				double mx = bodyW(s.body, s.mirrorZ);
				double a = side * (mx - 0.02), b = side * (mx + 0.2);
				obox(pose, buf, Math.min(a, b), s.belt + 0.02, s.mirrorZ - 0.08, Math.max(a, b), s.belt + 0.17, s.mirrorZ + 0.07, paintC);
			}
		}
	}

	private static void shadow(PoseStack.Pose pose, VertexConsumer buf, Spec s) {
		double len = s.body[s.body.length - 1][0], back = s.body[0][0], w = 0;
		for (double[] st : s.body) w = Math.max(w, st[3]);
		int c = 0x50000000, n = 16;
		double zc = (len + back) / 2, rz = (len - back) / 2 + 0.15, rx = w + 0.18;
		for (int i = 0; i < n; i++) {
			double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
			q(pose, buf, wx(0, zc), by + 0.02, wz(0, zc), c,
				wx(Math.cos(a0) * rx, zc + Math.sin(a0) * rz), by + 0.02, wz(Math.cos(a0) * rx, zc + Math.sin(a0) * rz), c,
				wx(Math.cos(a1) * rx, zc + Math.sin(a1) * rz), by + 0.02, wz(Math.cos(a1) * rx, zc + Math.sin(a1) * rz), c,
				wx(0, zc), by + 0.02, wz(0, zc), c);
		}
	}

	/** ring point i between stations k and k+1 (t in 0..1): value from the ring table */
	private static double lerpRing(double[][] tab, int k, int i, double t) { return tab[k][i] + (tab[k + 1][i] - tab[k][i]) * t; }

	/** thin dark panel lines across the top surface: the hood and the boot lid */
	private static void seams(PoseStack.Pose pose, VertexConsumer buf, Spec s) {
		if (s.cab == null) return;
		double front = s.cab[s.cab.length - 1][0] + 0.5, rear = s.cab[0][0] - 0.45;
		double[][] st = s.body;
		buildRings(st);
		for (double z : new double[] {front, rear}) {
			if (z > st[st.length - 1][0] - 0.3 || z < st[0][0] + 0.3) continue;
			for (int k = 0; k < st.length - 1; k++) {
				if (z < st[k][0] || z >= st[k + 1][0]) continue;
				double span = st[k + 1][0] - st[k][0], t = (z - st[k][0]) / span, t2 = Math.min(1, t + 0.02 / span), z2 = st[k][0] + t2 * span;
				for (int i = 3; i <= 8; i++) {
					int j = i + 1;
					q(pose, buf,
						wx(lerpRing(ringX, k, i, t), z), by + lerpRing(ringY, k, i, t) + 0.006, wz(lerpRing(ringX, k, i, t), z), 0xC00B0B0E,
						wx(lerpRing(ringX, k, j, t), z), by + lerpRing(ringY, k, j, t) + 0.006, wz(lerpRing(ringX, k, j, t), z), 0xC00B0B0E,
						wx(lerpRing(ringX, k, j, t2), z2), by + lerpRing(ringY, k, j, t2) + 0.006, wz(lerpRing(ringX, k, j, t2), z2), 0xC00B0B0E,
						wx(lerpRing(ringX, k, i, t2), z2), by + lerpRing(ringY, k, i, t2) + 0.006, wz(lerpRing(ringX, k, i, t2), z2), 0xC00B0B0E);
				}
				break;
			}
		}
	}

	/** soft radial glow facing forward or back (fan from an opaque centre to a transparent rim) */
	private static void glow(PoseStack.Pose pose, VertexConsumer buf, double x, double y, double z, double r, int col, int dir) {
		int edge = col & 0x00FFFFFF, n = 10;
		double cz = z + dir * 0.03;
		for (int i = 0; i < n; i++) {
			double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
			q(pose, buf, wx(x, cz), by + y, wz(x, cz), col,
				wx(x + Math.cos(a0) * r, cz), by + y + Math.sin(a0) * r * 0.6, wz(x + Math.cos(a0) * r, cz), edge,
				wx(x + Math.cos(a1) * r, cz), by + y + Math.sin(a1) * r * 0.6, wz(x + Math.cos(a1) * r, cz), edge,
				wx(x, cz), by + y, wz(x, cz), col);
		}
	}

	/** headlight glow + a faint beam on the road ahead, tail-light glow behind */
	private static void lamps(PoseStack.Pose pose, VertexConsumer buf, Spec s) {
		for (Part pt : s.parts) {
			double xm = (pt.x0 + pt.x1) / 2, ym = (pt.y0 + pt.y1) / 2;
			if (pt.kind == HEAD) {
				double zf = Math.max(pt.z0, pt.z1);
				glow(pose, buf, xm, ym, zf, 0.34, 0x90FFF0B0, 1);
				double yb = by + (wRel == null ? 0 : (wRel[0] + wRel[1]) / 2) + 0.04; // the beam lies on the road, it does not tilt with the body
				boolean rr = rot; rot = false;
				q(pose, buf, wx(xm - 0.1, zf), yb, wz(xm - 0.1, zf), 0x38FFF0B0, wx(xm + 0.1, zf), yb, wz(xm + 0.1, zf), 0x38FFF0B0,
					wx(xm + 0.75, zf + 6), yb, wz(xm + 0.75, zf + 6), 0x00FFF0B0, wx(xm - 0.75, zf + 6), yb, wz(xm - 0.75, zf + 6), 0x00FFF0B0);
				rot = rr;
			} else if (pt.kind == TAIL) {
				glow(pose, buf, xm, ym, Math.min(pt.z0, pt.z1), 0.3, 0x90FF2A2A, -1);
			}
		}
	}

	/** neon glow on the road around the sporty cars, in the paint colour */
	private static void underglow(PoseStack.Pose pose, VertexConsumer buf, Spec s) {
		double len = s.body[s.body.length - 1][0], back = s.body[0][0], w = 0;
		for (double[] st : s.body) w = Math.max(w, st[3]);
		double zc = (len + back) / 2, rz = (len - back) / 2, rx = w;
		int in = (paintC & 0x00FFFFFF) | 0x70000000, out = paintC & 0x00FFFFFF, n = 20;
		for (int i = 0; i < n; i++) {
			double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
			q(pose, buf,
				wx(Math.cos(a0) * rx * 0.8, zc + Math.sin(a0) * rz * 0.8), by + 0.03, wz(Math.cos(a0) * rx * 0.8, zc + Math.sin(a0) * rz * 0.8), in,
				wx(Math.cos(a1) * rx * 0.8, zc + Math.sin(a1) * rz * 0.8), by + 0.03, wz(Math.cos(a1) * rx * 0.8, zc + Math.sin(a1) * rz * 0.8), in,
				wx(Math.cos(a1) * (rx + 0.5), zc + Math.sin(a1) * (rz + 0.5)), by + 0.03, wz(Math.cos(a1) * (rx + 0.5), zc + Math.sin(a1) * (rz + 0.5)), out,
				wx(Math.cos(a0) * (rx + 0.5), zc + Math.sin(a0) * (rz + 0.5)), by + 0.03, wz(Math.cos(a0) * (rx + 0.5), zc + Math.sin(a0) * (rz + 0.5)), out);
		}
	}

	/** dark contact patch under a tyre so it sits on the road instead of floating */
	private static void patch(PoseStack.Pose pose, VertexConsumer buf, double cx, double cz, double hw, double rel) {
		int c = 0x80000000;
		double y = by + rel + 0.025;
		q(pose, buf, wx(cx - hw, cz - 0.16), y, wz(cx - hw, cz - 0.16), c, wx(cx + hw, cz - 0.16), y, wz(cx + hw, cz - 0.16), c,
			wx(cx + hw, cz + 0.16), y, wz(cx + hw, cz + 0.16), c, wx(cx - hw, cz + 0.16), y, wz(cx - hw, cz + 0.16), c);
	}

	/** tyre (12 sides), sidewall, rim with five spokes, brake disc and arch shadow */
	private static void wheel(PoseStack.Pose pose, VertexConsumer buf, int side, double cx, double cy, double cz, double r, double hw, float spinDeg, float steerDeg, Spec s, double archCy) {
		double sr = Math.toRadians(steerDeg), ss = Math.sin(sr), sc = Math.cos(sr);
		rot = true; // the arch belongs to the body
		// arch: dark disc on the body side, so the wheel sits in an opening
		double bwv = bodyW(s.body, cz) + 0.006;
		int segs = 28;
		int arch = 0xFF0C0C0F;
		for (int i = 0; i < segs; i++) {
			double a0 = Math.PI * 2 * i / segs, a1 = Math.PI * 2 * (i + 1) / segs, ra = r + 0.07;
			double y0 = archCy + Math.sin(a0) * ra, z0 = cz + Math.cos(a0) * ra, y1 = archCy + Math.sin(a1) * ra, z1 = cz + Math.cos(a1) * ra;
			if (y0 > s.belt - 0.08 && y1 > s.belt - 0.08) continue;
			flatQuad(pose, buf, side * bwv, archCy, cz, y0, z0, y1, z1, archCy, cz, arch);
			double rb = ra + 0.05; // flare: a steel-grey band around the opening
			flatQuad(pose, buf, side * (bwv + 0.002), archCy + Math.sin(a0) * ra, cz + Math.cos(a0) * ra, archCy + Math.sin(a1) * ra, cz + Math.cos(a1) * ra, archCy + Math.sin(a1) * rb, cz + Math.cos(a1) * rb, archCy + Math.sin(a0) * rb, cz + Math.cos(a0) * rb, 0xFF3A3C46);
		}
		rot = false; // the tyre sits on the road
		// local (x offset from wheel centre, y, z) to car space, with steering about the wheel's vertical axis
		double[] o = new double[3];
		int[] tyre = {0xFF141519, 0xFF1F2026};
		for (int i = 0; i < segs; i++) {
			double a0 = Math.toRadians(spinDeg) + Math.PI * 2 * i / segs, a1 = a0 + Math.PI * 2 / segs;
			double[] p00 = wp(cx, cy, cz, -hw, r, a0, sc, ss), p10 = wp(cx, cy, cz, hw, r, a0, sc, ss), p11 = wp(cx, cy, cz, hw, r, a1, sc, ss), p01 = wp(cx, cy, cz, -hw, r, a1, sc, ss);
			int col = lit(tyre[i & 1], 0, Math.sin((a0 + a1) / 2), Math.cos((a0 + a1) / 2));
			q(pose, buf, p00[0], p00[1], p00[2], col, p10[0], p10[1], p10[2], col, p11[0], p11[1], p11[2], col, p01[0], p01[1], p01[2], col);
		}
		double outer = side * hw;      // outer face offset along the axle
		double spokeR = r * 0.66, sidewall = r * 0.7;
		int wall = lit(0xFF101114, side, 0, 0), rim = lit(0xFF30323A, side, 0, 0), chrome = lit(0xFFD0D4DE, side, 0, 0), disc = lit(0xFF3E4048, side, 0, 0), caliper = lit(s.sporty ? 0xFFC8202A : 0xFF565A66, side, 0, 0);
		for (int i = 0; i < segs; i++) {
			double a0 = Math.toRadians(spinDeg) + Math.PI * 2 * i / segs, a1 = a0 + Math.PI * 2 / segs;
			double[] a = wp(cx, cy, cz, outer, r, a0, sc, ss), b = wp(cx, cy, cz, outer, r, a1, sc, ss), c = wp(cx, cy, cz, outer, sidewall, a1, sc, ss), d = wp(cx, cy, cz, outer, sidewall, a0, sc, ss);
			q(pose, buf, a[0], a[1], a[2], wall, b[0], b[1], b[2], wall, c[0], c[1], c[2], wall, d[0], d[1], d[2], wall);
			double[] ce = wp(cx, cy, cz, outer, 0, 0, sc, ss);
			double[] e = wp(cx, cy, cz, outer, sidewall, a0, sc, ss), f = wp(cx, cy, cz, outer, sidewall, a1, sc, ss);
			q(pose, buf, ce[0], ce[1], ce[2], disc, e[0], e[1], e[2], rim, f[0], f[1], f[2], rim, ce[0], ce[1], ce[2], disc);
		}
		double ox = outer + side * 0.004;
		for (int k = 0; k < 5; k++) { // spokes: tapered bars
			double a = Math.toRadians(spinDeg) + Math.PI * 2 * k / 5;
			double da = 0.17; // half angle of the spoke at the rim end
			double[] in1 = wp(cx, cy, cz, ox, r * 0.1, a - 0.5, sc, ss), in2 = wp(cx, cy, cz, ox, r * 0.1, a + 0.5, sc, ss);
			double[] o1 = wp(cx, cy, cz, ox, spokeR, a + da, sc, ss), o2 = wp(cx, cy, cz, ox, spokeR, a - da, sc, ss);
			q(pose, buf, in1[0], in1[1], in1[2], chrome, in2[0], in2[1], in2[2], chrome, o1[0], o1[1], o1[2], chrome, o2[0], o2[1], o2[2], chrome);
		}
		// hub cap
		for (int i = 0; i < 6; i++) {
			double a0 = Math.PI * 2 * i / 6, a1 = Math.PI * 2 * (i + 1) / 6;
			double[] ce = wp(cx, cy, cz, ox + side * 0.004, 0, 0, sc, ss), a = wp(cx, cy, cz, ox + side * 0.004, r * 0.16, a0, sc, ss), b = wp(cx, cy, cz, ox + side * 0.004, r * 0.16, a1, sc, ss);
			q(pose, buf, ce[0], ce[1], ce[2], chrome, a[0], a[1], a[2], chrome, b[0], b[1], b[2], chrome, ce[0], ce[1], ce[2], chrome);
		}
		// caliper (fixed to the car, not spinning): small block behind the spokes at the back of the disc
		double[] c1 = wp(cx, cy, cz, ox - side * 0.02, r * 0.5, Math.PI * 0.5 - 0.35, sc, ss), c2 = wp(cx, cy, cz, ox - side * 0.02, r * 0.5, Math.PI * 0.5 + 0.35, sc, ss);
		double[] c3 = wp(cx, cy, cz, ox - side * 0.02, r * 0.66, Math.PI * 0.5 + 0.3, sc, ss), c4 = wp(cx, cy, cz, ox - side * 0.02, r * 0.66, Math.PI * 0.5 - 0.3, sc, ss);
		q(pose, buf, c1[0], c1[1], c1[2], caliper, c2[0], c2[1], c2[2], caliper, c3[0], c3[1], c3[2], caliper, c4[0], c4[1], c4[2], caliper);
	}

	/** point on a wheel: axle offset ax, radius rr at angle a in the (y,z) plane, steered about the centre; returns world xyz */
	private static double[] wp(double cx, double cy, double cz, double ax, double rr, double a, double sc, double ss) {
		double lz = Math.cos(a) * rr, ly = Math.sin(a) * rr;
		double rx = ax * sc + lz * ss, rz = -ax * ss + lz * sc;
		return new double[] {wx(cx + rx, cz + rz), by + cy + ly, wz(cx + rx, cz + rz)};
	}

	// ---------------------------------------------------------------- menu tile

	/** side view built from the same stations */
	static void preview(GuiGraphicsExtractor g, int model, int cx, int cy, int paint) {
		Spec s = SPECS[model];
		float sc = 6.2f;
		int ground = cy + 7;
		double zMin = s.body[0][0], zMax = s.body[s.body.length - 1][0];
		int rgb = paint & 0x00FFFFFF, bl = cx - 16, br = cx + 16; // stays inside its own tile
		Render.round(g, bl, cy - 11, br, ground + 4, 4, 0x30000000 | rgb);        // backdrop tinted by the paint
		g.fill(bl + 3, ground + 1, br - 3, ground + 2, 0x30FFFFFF);                // road line
		Render.outline(g, bl, cy - 11, br, ground + 4, 4, 0x44000000 | rgb);       // border
		for (int px = (int) Math.floor(zMin * sc); px <= (int) Math.ceil(zMax * sc); px++) {
			double z = px / sc;
			double yb = interp(s.body, z, 1), yt = interp(s.body, z, 2);
			if (!Double.isNaN(yt) && yt > yb) g.fill(cx + px, Math.round((float) (ground - yt * sc)), cx + px + 1, Math.round((float) (ground - yb * sc)), paint);
			if (s.cab != null && z >= s.cab[0][0] && z <= s.cab[s.cab.length - 1][0]) {
				double cb = interp(s.cab, z, 1), ct = interp(s.cab, z, 2);
				if (ct > cb + 0.02) {
					g.fill(cx + px, Math.round((float) (ground - ct * sc)), cx + px + 1, Math.round((float) (ground - cb * sc)), 0xFF8FB4D8);
					g.fill(cx + px, Math.round((float) (ground - ct * sc)), cx + px + 1, Math.round((float) (ground - ct * sc)) + 1, paint);
				}
			}
		}
		for (double[] w : s.wheels) {
			int wx = Math.round(cx + (float) w[2] * sc), wy = Math.round(ground - (float) w[1] * sc), r = Math.max(2, Math.round((float) w[3] * sc));
			g.fill(wx - r, wy - r, wx + r, wy + r, 0xFF17181C);
			g.fill(wx - r / 2, wy - r / 2, wx + r / 2, wy + r / 2, 0xFFC2C6D0);
		}
		int ly = Math.round(ground - 0.55f * sc), fx = cx + (int) Math.floor(zMax * sc), rx = cx + (int) Math.ceil(zMin * sc);
		g.fill(fx, ly - 1, fx + 3, ly + 1, 0x50FFF3C4); // head and tail lamps with a little glow
		g.fill(fx - 1, ly - 1, fx + 1, ly + 1, 0xFFFFF3C4);
		g.fill(rx - 2, ly - 1, rx, ly + 1, 0x50FF3030);
		g.fill(rx, ly - 1, rx + 1, ly + 1, 0xFFFF3030);
	}

	private static double interp(double[][] st, double z, int col) {
		if (z < st[0][0] || z > st[st.length - 1][0]) return Double.NaN;
		for (int k = 0; k < st.length - 1; k++)
			if (z <= st[k + 1][0]) return st[k][col] + (st[k + 1][col] - st[k][col]) * (z - st[k][0]) / (st[k + 1][0] - st[k][0]);
		return st[st.length - 1][col];
	}
}
