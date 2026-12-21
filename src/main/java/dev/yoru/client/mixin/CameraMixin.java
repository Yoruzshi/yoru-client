package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.StretchedRes;
import dev.yoru.client.modules.Zoom;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.Projection;

/** Stretched Res: the world projection takes the chosen aspect ratio instead of the window's; the HUD uses its own projection and is untouched. */
@Mixin(Camera.class)
public class CameraMixin {
	@Shadow @Final private Projection projection;

	@Inject(method = "setupPerspective", at = @At("HEAD"), cancellable = true)
	private void yoru$stretch(float near, float far, float fov, float width, float height, CallbackInfo ci) {
		StretchedRes m = StretchedRes.INSTANCE;
		if (m == null || !m.isEnabled()) return;
		projection.setupPerspective(near, far, fov, height * m.ratio(), height); // argument order as Camera.update calls it: near, far, fov, width, height
		ci.cancel();
	}

	/** Zoom: divide the FOV here, in the same frame the camera is set up (see Zoom). */
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void yoru$zoom(float partialTicks, CallbackInfoReturnable<Float> cir) {
		Zoom z = Zoom.INSTANCE;
		if (z == null) return;
		double d = z.divisor();
		if (d > 1.001) cir.setReturnValue((float) (cir.getReturnValue() / d));
	}
}
