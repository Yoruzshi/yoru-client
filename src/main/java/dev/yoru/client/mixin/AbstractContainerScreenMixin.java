package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.ItemScroller;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	@SuppressWarnings("unchecked")
	@Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
	private void yoru$scroll(double mouseX, double mouseY, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> cir) {
		AbstractContainerScreen<AbstractContainerMenu> self = (AbstractContainerScreen<AbstractContainerMenu>) (Object) this;
		Slot hovered = self.hoveredSlot;
		if (hovered == null || scrollY == 0) return;
		if (ItemScroller.INSTANCE != null && ItemScroller.INSTANCE.isEnabled()
				&& ItemScroller.INSTANCE.handleScroll(self.getMenu(), hovered, scrollY)) {
			cir.setReturnValue(true);
		}
	}
}
