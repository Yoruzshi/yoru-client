package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;

/** Skips vanilla's "Mojang Studios" splash entirely - resource reloading still runs in tick(), only the visuals here change. */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
	// Draws nothing at all: at boot this just stays blank until our own title-screen intro takes over, and for a
	// quick in-game pack reload (Low Fire, Low Shield, Saturation...) nothing visibly interrupts the game.
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void yoru$ownSplash(GuiGraphicsExtractor g, CallbackInfo ci) {
		ci.cancel();
	}
}
