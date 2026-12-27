package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.yoru.client.modules.FancyViewModel;
import dev.yoru.client.render.Model4D;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * 26.4 moved first-person hand/item rendering here from PlayerItemInHandLayer (renderItemHeldToEye is still mixed
 * into but no longer the live code path, which is why Fancy View Model had no visible effect) - this is the one
 * that actually runs for your own first-person view.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class FirstPersonHandsAndItemsRendererMixin {
	/** Draws the character's 4D arm/hand pieces on the first-person arm (they use the arm's own coordinates, shifted to its shoulder). */
	@Inject(method = "submitPlayerArm", at = @At("TAIL"))
	private void yoru$hand4d(PoseStack pose, SubmitNodeCollector collector, int light, float f1, float f2, InteractionHand hand, HumanoidArm arm, PlayerRenderState state, CallbackInfo ci) {
		var cs = dev.yoru.client.modules.CharacterSkins.INSTANCE;
		var m4 = cs != null && cs.isEnabled() ? cs.model4d() : null;
		if (m4 == null) return;
		final int part = arm == HumanoidArm.RIGHT ? 2 : 3;
		if (!m4.has(part)) return;
		Object rt = Model4D.renderType(m4.texture);
		if (rt == null) return;
		pose.pushPose();
		pose.translate((arm == HumanoidArm.RIGHT ? -5f : 5f) / 16f, 2f / 16f, 0f);
		collector.submitCustomGeometry(pose, Model4D.renderType(m4.texture), (p, buf) -> m4.emit(part, p, buf, light));
		pose.popPose();
	}

	@Inject(method = "submitArmWithItem", at = @At("HEAD"))
	private void yoru$fancyViewModel(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, float f1, float f2,
			InteractionHand hand, float f3, ItemStack stack, float f4, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		if (FancyViewModel.INSTANCE != null && FancyViewModel.INSTANCE.isEnabled()) FancyViewModel.INSTANCE.apply(pose);
	}
}
