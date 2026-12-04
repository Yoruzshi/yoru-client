package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import dev.yoru.client.gui.bg.Backdrop;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;

/** Skins the server-list screen's background with the client's own Night Sky scene instead of the vanilla one. */
@Mixin(Screen.class)
public class JoinMultiplayerScreenMixin {
	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void yoru$serverListBg(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		if (!((Object) this instanceof JoinMultiplayerScreen self)) return;
		Backdrop.nightSky(g, self.width, self.height, net.minecraft.client.Minecraft.getInstance());
		ci.cancel();
	}
}
