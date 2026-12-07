package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.yoru.client.modules.PvpPacks;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;

/** "Small Pop" (Totem Skins): shrinks the totem activation animation instead of the full-size vanilla pop. */
@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {
	@Inject(method = "renderItemActivationAnimation", at = @At("HEAD"))
	private void yoru$preScale(PlayerRenderState state, PoseStack poseStack, float partialTick, SubmitNodeCollector collector, CallbackInfo ci) {
		if (small()) { poseStack.pushPose(); poseStack.scale(0.55f, 0.55f, 0.55f); }
	}

	@Inject(method = "renderItemActivationAnimation", at = @At("TAIL"))
	private void yoru$postScale(PlayerRenderState state, PoseStack poseStack, float partialTick, SubmitNodeCollector collector, CallbackInfo ci) {
		if (small()) poseStack.popPose();
	}

	private static boolean small() {
		return PvpPacks.INSTANCE != null && PvpPacks.INSTANCE.isEnabled() && PvpPacks.INSTANCE.totemSmallPop.value;
	}
}
