package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;

/** World / server lists sit on one soft rounded panel instead of vanilla's tiled background and hard separators. */
@Mixin(AbstractSelectionList.class)
public abstract class ListStyleMixin {
	@Inject(method = "extractListBackground", at = @At("HEAD"), cancellable = true)
	private void yoru$panel(GuiGraphicsExtractor g, CallbackInfo ci) {
		AbstractWidget w = (AbstractWidget) (Object) this;
		Render.round(g, w.getX(), w.getY(), w.getX() + w.getWidth(), w.getY() + w.getHeight(), 8, Render.alpha(0x14101A, 150));
		Render.outline(g, w.getX(), w.getY(), w.getX() + w.getWidth(), w.getY() + w.getHeight(), 8, Render.alpha(0xFFFFFF, 30));
		ci.cancel();
	}

	@Inject(method = "extractListSeparators", at = @At("HEAD"), cancellable = true)
	private void yoru$noSeparators(GuiGraphicsExtractor g, CallbackInfo ci) { ci.cancel(); }
}
