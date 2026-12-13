package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.network.chat.Component;

/** Swap vanilla's "Mojang Studios" splash for a plain Yoru screen - resource reloading still runs in tick(), only the visuals here change. */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void yoru$ownSplash(GuiGraphicsExtractor g, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
		g.fill(0, 0, w, h, 0xFF07060C);
		g.centeredText(mc.font, Component.literal("YORU"), w / 2, h / 2, 0xFFFFFFFF);
		ci.cancel();
	}
}
