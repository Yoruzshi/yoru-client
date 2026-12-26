package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;

/**
 * Replaces vanilla's Mojang splash. At boot it shows the client's own loader (Hoshi's starlit night, see Splash);
 * once a world is open nothing is drawn, so a pack reload never covers the game. Reloading itself still runs in tick().
 */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
	@Shadow private float currentProgress;
	private static final long START = System.currentTimeMillis();

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void yoru$ownSplash(GuiGraphicsExtractor g, CallbackInfo ci) {
		ci.cancel();
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) return;
		dev.yoru.client.gui.Splash.draw(g, g.guiWidth(), g.guiHeight(), currentProgress, System.currentTimeMillis() - START, 1f);
	}
}
