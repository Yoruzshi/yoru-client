package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.modules.TabListMod;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;

// 26.4 moved tab list rendering off Hud.extractTabList entirely, onto PlayerTabOverlay.extractRenderState.
@Mixin(PlayerTabOverlay.class)
public class HudMixin {
	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void yoru$sizeStart(GuiGraphicsExtractor g, CallbackInfo ci) {
		float s = TabListMod.INSTANCE != null && TabListMod.INSTANCE.isEnabled() ? TabListMod.INSTANCE.scale() : 1f;
		if (s != 1f) {
			float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().scale(s, s);
			g.pose().translate(-cx, -cy);
		}
	}

	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void yoru$sizeEnd(GuiGraphicsExtractor g, CallbackInfo ci) {
		float s = TabListMod.INSTANCE != null && TabListMod.INSTANCE.isEnabled() ? TabListMod.INSTANCE.scale() : 1f;
		if (s != 1f) g.pose().popMatrix();
	}
}
