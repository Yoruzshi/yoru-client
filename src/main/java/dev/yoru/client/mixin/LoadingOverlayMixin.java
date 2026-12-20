package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.util.Logo;
import dev.yoru.client.util.Render;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;

/**
 * Replaces vanilla's Mojang splash. At boot it shows the client's own loader (plum background, soft pink progress bar);
 * once a world is open nothing is drawn, so a pack reload never covers the game. Reloading itself still runs in tick().
 */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
	@Shadow private float currentProgress;

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void yoru$ownSplash(GuiGraphicsExtractor g, CallbackInfo ci) {
		ci.cancel();
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) return;
		int w = g.guiWidth(), h = g.guiHeight(), bw = Math.min(160, w / 2), bx = (w - bw) / 2, by = h / 2 + 14;
		g.fillGradient(0, 0, w, h, 0xFF2A1E2C, 0xFF160F19);
		int lh = Math.min(h * 2 / 5, 100);
		if (Logo.hasFull()) Logo.drawFull(g, (w - Logo.fullWidth(lh)) / 2, h / 2 - lh + 6, lh);
		else {
			g.pose().pushMatrix();
			g.pose().translate(w / 2f, h / 2f - 22);
			g.pose().scale(2f, 2f);
			g.centeredText(mc.font, "YORU CLIENT", 0, 0, 0xFFF3B8D4);
			g.pose().popMatrix();
		}
		Render.round(g, bx, by, bx + bw, by + 4, 2, 0x33FFFFFF);
		int fill = Math.max(4, (int) (bw * Math.min(1f, Math.max(0f, currentProgress))));
		Render.round(g, bx, by, bx + fill, by + 4, 2, 0xFFF3B8D4);
	}
}
