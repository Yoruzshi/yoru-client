package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.yoru.client.modules.FancyViewModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;

/** Nudges the pose used to render your own held item in first person, for the Fancy View Model module. */
@Mixin(PlayerItemInHandLayer.class)
public class PlayerItemInHandLayerMixin {
	@Inject(method = "renderItemHeldToEye", at = @At("HEAD"))
	private void yoru$fancyViewModel(AvatarRenderState state, HumanoidArm arm, PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		if (FancyViewModel.INSTANCE != null && FancyViewModel.INSTANCE.isEnabled()) FancyViewModel.INSTANCE.apply(pose);
	}
}
