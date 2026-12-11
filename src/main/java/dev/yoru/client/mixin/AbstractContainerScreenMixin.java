package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.ItemScroller;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	// 26.4 wrapped Slot in SlotWidget and dropped the hoveredSlot field for a getter - no more @Shadow field.
	@Shadow protected abstract SlotWidget getHoveredSlot();
	@Shadow public abstract AbstractContainerMenu getMenu();

	@Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
	private void yoru$scroll(double mouseX, double mouseY, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> cir) {
		SlotWidget widget = getHoveredSlot();
		Slot hovered = widget == null ? null : widget.getSlot();
		if (hovered == null || scrollY == 0) return;
		if (ItemScroller.INSTANCE != null && ItemScroller.INSTANCE.isEnabled()
				&& ItemScroller.INSTANCE.handleScroll(getMenu(), hovered, scrollY)) {
			cir.setReturnValue(true);
		}
	}
}
