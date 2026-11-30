package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.Zoom;
import net.minecraft.client.Camera;

@Mixin(Camera.class)
public class CameraMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void yoru$zoom(CallbackInfoReturnable<Float> cir) {
		if (dev.yoru.client.modules.FovChanger.INSTANCE != null && dev.yoru.client.modules.FovChanger.INSTANCE.isEnabled())
			cir.setReturnValue(dev.yoru.client.modules.FovChanger.INSTANCE.apply(cir.getReturnValue()));
		if (Zoom.INSTANCE != null) cir.setReturnValue(Zoom.INSTANCE.apply(cir.getReturnValue()));
	}
}
