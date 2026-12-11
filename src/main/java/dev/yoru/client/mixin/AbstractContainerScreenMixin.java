package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.ItemScroller;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

// 26.4 moved scroll handling from AbstractContainerScreen.mouseScrolled onto each SlotWidget's own mouseScrolled.
@Mixin(SlotWidget.class)
public abstract class AbstractContainerScreenMixin {
	@Shadow public abstract Slot slot();

	@Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
	private void yoru$scroll(double mouseX, double mouseY, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> cir) {
		Slot hovered = slot();
		if (hovered == null || scrollY == 0) return;
		Player player = Minecraft.getInstance().player;
		AbstractContainerMenu menu = player == null ? null : player.containerMenu;
		if (menu == null) return;
		if (ItemScroller.INSTANCE != null && ItemScroller.INSTANCE.isEnabled()
				&& ItemScroller.INSTANCE.handleScroll(menu, hovered, scrollY)) {
			cir.setReturnValue(true);
		}
	}
}
