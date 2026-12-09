package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.util.Render;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;

/** Replaces Mojang's splash/progress screen with Yoru's own branding - nobody asked for the real one either. */
@Mixin(LoadingOverlay.class)
public class LoadingOverlayMixin {
	@Shadow private float currentProgress;
	private long yoru$start = -1;

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void yoru$render(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		ci.cancel();
		if (yoru$start < 0) yoru$start = System.currentTimeMillis();
		long t = System.currentTimeMillis() - yoru$start;
		int w = g.guiWidth(), h = g.guiHeight();
		g.fill(0, 0, w, h, 0xFF0A0A10);

		float fade = Math.min(1f, t / 500f);
		float pulse = 0.85f + 0.15f * (float) Math.sin(t / 260.0);
		int a = (int) (255 * fade);
		int red = Render.alpha(0xC01C22, a);
		int cx = w / 2, cy = h / 2 - 16, wing = (int) (44 * pulse);

		// two mirrored bars meeting at a point, like a wing/crest mark
		g.pose().pushMatrix();
		g.pose().translate(cx, cy + 20);
		g.pose().rotate(-0.55f);
		g.fill(0, -3, wing, 3, red);
		g.pose().popMatrix();
		g.pose().pushMatrix();
		g.pose().translate(cx, cy + 20);
		g.pose().scale(-1, 1);
		g.pose().rotate(-0.55f);
		g.fill(0, -3, wing, 3, red);
		g.pose().popMatrix();

		g.centeredText(Minecraft.getInstance().font, "YORU", cx, cy + 34, Render.alpha(0xFFFFFF, a));

		int bw = 160, bx = cx - bw / 2, by = h - 36;
		g.fill(bx, by, bx + bw, by + 3, 0x33FFFFFF);
		g.fill(bx, by, bx + (int) (bw * currentProgress), by + 3, red);
	}
}
