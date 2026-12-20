package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;

/** Every vanilla button becomes a soft rounded glass pill (Cozy). Labels are untouched. */
@Mixin(AbstractButton.class)
public abstract class ButtonStyleMixin {
	@Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
	private void yoru$glass(GuiGraphicsExtractor g, CallbackInfo ci) {
		AbstractWidget w = (AbstractWidget) (Object) this;
		boolean hot = (w.isHovered() || w.isFocused()) && w.active;
		int x = w.getX(), y = w.getY(), x2 = x + w.getWidth(), y2 = y + w.getHeight(), r = Math.min(w.getHeight() / 2, 8);
		Render.round(g, x, y + 1, x2, y2 + 1, r, Render.alpha(0x000000, 50)); // soft shadow
		Render.round(g, x, y, x2, y2, r, Render.alpha(Render.lerp(0xFF1E1822, 0xFFFFFFFF, hot ? 0.2f : 0f), w.active ? 190 : 100));
		Render.outline(g, x, y, x2, y2, r, Render.alpha(0xFFFFFF, hot ? 110 : w.active ? 45 : 22));
		ci.cancel();
	}
}
