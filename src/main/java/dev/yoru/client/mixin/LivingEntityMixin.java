package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.SwingSpeed;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	@Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
	private void yoru$swing(CallbackInfoReturnable<Integer> cir) {
		if ((Object) this == Minecraft.getInstance().player && SwingSpeed.INSTANCE != null && SwingSpeed.INSTANCE.isEnabled())
			cir.setReturnValue(SwingSpeed.INSTANCE.apply(cir.getReturnValue()));
	}
}
