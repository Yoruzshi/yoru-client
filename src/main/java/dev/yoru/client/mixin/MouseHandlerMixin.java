package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.modules.Zoom;
import dev.yoru.client.modules.MediaWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void yoru$scroll(long window, double dx, double dy, CallbackInfo ci) {
		if (Zoom.INSTANCE != null && Zoom.INSTANCE.scroll(dy)) ci.cancel();
	}

	/** Left clicks on the media controls while chat is open. */
	@Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
	private void yoru$button(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (action != 1 || !(mc.gui.screen() instanceof ChatScreen) || MediaWidget.INSTANCE == null) return;
		var self = (MouseHandler) (Object) this;
		var win = mc.getWindow();
		if (MediaWidget.INSTANCE.click(self.getScaledXPos(win), self.getScaledYPos(win), win.getGuiScaledWidth(), win.getGuiScaledHeight())) ci.cancel();
	}
}
