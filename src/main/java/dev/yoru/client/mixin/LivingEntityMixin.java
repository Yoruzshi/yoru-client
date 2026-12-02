package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.SwingSpeed;
import dev.yoru.client.modules.TotemCounter;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
	@Inject(method = "handleEntityEvent", at = @At("HEAD"))
	private void yoru$totem(byte id, CallbackInfo ci) {
		if (id == 35 && TotemCounter.INSTANCE != null) TotemCounter.INSTANCE.onPop((LivingEntity) (Object) this);
		if (id == 2 && dev.yoru.client.modules.HitCounter.INSTANCE != null) dev.yoru.client.modules.HitCounter.INSTANCE.onHurt((LivingEntity) (Object) this);
	}

	@Inject(method = "getModifiedSwingDuration", at = @At("RETURN"), cancellable = true)
	private void yoru$swing(CallbackInfoReturnable<Integer> cir) {
		if ((Object) this == Minecraft.getInstance().player && SwingSpeed.INSTANCE != null && SwingSpeed.INSTANCE.isEnabled())
			cir.setReturnValue(SwingSpeed.INSTANCE.apply(cir.getReturnValue()));
	}
}
