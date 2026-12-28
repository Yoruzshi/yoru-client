package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.TimeChanger;

@Mixin(targets = "net.minecraft.client.ClientClockManager$ClientClockInstance")
public class ClockInstanceMixin {
	@Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true)
	private void yoru$time(CallbackInfoReturnable<Long> cir) {
		long t = TimeChanger.override(cir.getReturnValue());
		if (t >= 0) cir.setReturnValue(t);
	}

	@Inject(method = "partialTick", at = @At("RETURN"), cancellable = true)
	private void yoru$still(CallbackInfoReturnable<Float> cir) {
		if (TimeChanger.INSTANCE != null && TimeChanger.INSTANCE.isEnabled()) cir.setReturnValue(0f);
	}
}
