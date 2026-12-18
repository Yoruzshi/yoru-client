package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.modules.StretchedRes;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.Projection;

/** Stretched Res: the world projection takes the chosen aspect ratio instead of the window's; the HUD uses its own projection and is untouched. */
@Mixin(Camera.class)
public class CameraMixin {
	@Shadow @Final private Projection projection;

	@Inject(method = "setupPerspective", at = @At("HEAD"), cancellable = true)
	private void yoru$stretch(float fov, float width, float height, float near, float far, CallbackInfo ci) {
		StretchedRes m = StretchedRes.INSTANCE;
		if (m == null || !m.isEnabled()) return;
		projection.setupPerspective(fov, height * m.ratio(), height, near, far);
		ci.cancel();
	}
}
