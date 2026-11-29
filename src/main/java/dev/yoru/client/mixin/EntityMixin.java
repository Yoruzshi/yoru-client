package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.Highlight;
import net.minecraft.world.entity.Entity;

@Mixin(Entity.class)
public class EntityMixin {
	@Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
	private void yoru$color(CallbackInfoReturnable<Integer> cir) {
		Entity self = (Entity) (Object) this;
		if (Highlight.INSTANCE != null && Highlight.INSTANCE.shouldGlow(self) && !self.isCurrentlyGlowing()) cir.setReturnValue(Highlight.INSTANCE.color(self));
	}
}
