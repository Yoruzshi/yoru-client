package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.Highlight;
import dev.yoru.client.modules.KillEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

@Mixin(Minecraft.class)
public class MinecraftMixin {
	@Shadow public HitResult hitResult;

	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
	private void yoru$glow(Entity e, CallbackInfoReturnable<Boolean> cir) {
		if (Highlight.INSTANCE != null && Highlight.INSTANCE.shouldGlow(e)) cir.setReturnValue(true);
	}

	@Inject(method = "startAttack", at = @At("HEAD"))
	private void yoru$trackKillTarget(CallbackInfoReturnable<Boolean> cir) {
		if (hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living
				&& living != ((Minecraft) (Object) this).player && KillEffects.INSTANCE != null
				&& KillEffects.INSTANCE.isEnabled()) {
			KillEffects.INSTANCE.trackTarget(living);
		}
	}
}
