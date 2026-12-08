package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.modules.Headless;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Headless cosmetic: fully hides the head model (not just something drawn over it) for your own player only. */
@Mixin(PlayerModel.class)
public class PlayerModelMixin {
	@Shadow @Final protected ModelPart head;
	@Shadow @Final protected ModelPart hat;

	@Inject(method = "setupAnim", at = @At("TAIL"))
	private void yoru$headless(AvatarRenderState state, CallbackInfo ci) {
		var player = Minecraft.getInstance().player;
		if (Headless.INSTANCE != null && Headless.INSTANCE.isEnabled() && player != null && state.id == player.getId()) {
			head.visible = false;
			hat.visible = false;
		}
	}
}
