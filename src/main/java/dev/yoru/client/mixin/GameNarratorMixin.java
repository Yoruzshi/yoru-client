package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.GameNarrator;

/**
 * Nobody asked for the narrator - cancel it at the source instead of just flipping the option, since the
 * option-based fix in YoruClient.tick() runs too late to catch the very first announcement on boot.
 */
@Mixin(GameNarrator.class)
public class GameNarratorMixin {
	@Inject(method = "narrateMessage", at = @At("HEAD"), cancellable = true)
	private void yoru$silence(String message, boolean force, CallbackInfo ci) {
		ci.cancel();
	}
}
