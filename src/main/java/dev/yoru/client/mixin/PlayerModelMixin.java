package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.modules.Headless;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Headless cosmetic: fully hides the head model (not just something drawn over it) for your own player only. */
@Mixin(PlayerModel.class)
public class PlayerModelMixin {
	// head/hat are declared on the HumanoidModel superclass, not PlayerModel itself, but they're public final
	// fields, so plain Java field access works here - @Shadow would need to target HumanoidModel instead.
	@Inject(method = "setupAnim", at = @At("TAIL"))
	private void yoru$headless(AvatarRenderState state, CallbackInfo ci) {
		PlayerModel<?> self = (PlayerModel<?>) (Object) this;
		var player = Minecraft.getInstance().player;
		if (Headless.INSTANCE != null && Headless.INSTANCE.isEnabled() && player != null && state.id == player.getId()) {
			self.head.visible = false;
			self.hat.visible = false;
		}
	}
}
