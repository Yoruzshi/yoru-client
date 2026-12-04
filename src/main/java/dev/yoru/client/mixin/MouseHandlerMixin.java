package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.modules.ItemScroller;
import dev.yoru.client.modules.Zoom;
import net.minecraft.client.MouseHandler;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void yoru$scroll(long window, double dx, double dy, CallbackInfo ci) {
		if (Zoom.INSTANCE != null && Zoom.INSTANCE.scroll(dy)) { ci.cancel(); return; }
		if (ItemScroller.INSTANCE != null) ItemScroller.INSTANCE.onScroll(dy);
	}
}
