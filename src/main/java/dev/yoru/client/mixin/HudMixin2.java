package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.modules.SlotHighlighter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Slot Highlighter on the hotbar: fills the slot before the item is drawn. */
@Mixin(Hud.class)
public class HudMixin2 {
	@Inject(method = "extractSlot", at = @At("HEAD"))
	private void yoru$hotbar(GuiGraphicsExtractor g, int x, int y, Player player, ItemStack stack, int seed, CallbackInfo ci) {
		var m = SlotHighlighter.INSTANCE;
		if (m == null || !m.isEnabled() || !m.hotbar.value) return;
		int c = m.colorFor(stack);
		if (c != 0) g.fill(x, y, x + 16, y + 16, c);
	}
}
