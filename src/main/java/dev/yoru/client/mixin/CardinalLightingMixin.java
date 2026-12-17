package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.NoShadows;
import net.minecraft.core.Direction;
import net.minecraft.world.level.CardinalLighting;

/** No Shadows > Flat blocks: every face is lit the same as the top face. */
@Mixin(CardinalLighting.class)
public class CardinalLightingMixin {
	@Inject(method = "byFace", at = @At("HEAD"), cancellable = true)
	private void yoru$flat(Direction dir, CallbackInfoReturnable<Float> cir) {
		if (NoShadows.INSTANCE != null && NoShadows.INSTANCE.isEnabled() && NoShadows.INSTANCE.flat.value) cir.setReturnValue(1.0f);
	}
}
