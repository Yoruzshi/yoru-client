package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.yoru.client.modules.FancyViewModel;
import dev.yoru.client.modules.SwingStyles;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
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
	@Inject(method = "submitArmWithItem", at = @At("HEAD"))
	private void yoru$fancyViewModel(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, float f1, float f2,
			InteractionHand hand, float f3, ItemStack stack, float f4, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		if (FancyViewModel.INSTANCE != null && FancyViewModel.INSTANCE.isEnabled()) FancyViewModel.INSTANCE.apply(pose);
	}

	// Both swing entry points: 26.4 picks one per item (whack / stab), and the plain whack lands in the attack transform.
	@Inject(method = "applyItemSwingAnimation", at = @At("HEAD"), cancellable = true)
	private void yoru$swingStyle(InteractionHand hand, float swing, PoseStack pose, LivingEntity.SwingDescription description, int i, HumanoidArm arm, CallbackInfo ci) {
		if (SwingStyles.INSTANCE != null && SwingStyles.INSTANCE.apply(pose, arm, swing)) ci.cancel();
	}

	@Inject(method = "applyItemArmAttackTransform", at = @At("HEAD"), cancellable = true)
	private void yoru$swingStyle2(PoseStack pose, HumanoidArm arm, float swing, CallbackInfo ci) {
		if (SwingStyles.INSTANCE != null && SwingStyles.INSTANCE.apply(pose, arm, swing)) ci.cancel();
	}
}
