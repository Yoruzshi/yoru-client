package dev.yoru.client.mixin;

import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.commands.RenderPass;

import dev.yoru.client.modules.InstantSky;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.world.level.MoonPhase;

/** Draws Sky Packs' instant cube sky right after the vanilla sky disc, and hides the vanilla sunrise, sun, moon and stars over it. */
@Mixin(SkyRenderer.class)
public class SkyRendererMixin {
	@Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true)
	private void yoru$cube(RenderPass pass, PoseStack ps, float sunAngle, Vector4fc color, CallbackInfo ci) {
		if (InstantSky.draw(pass)) ci.cancel();
	}

	@Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), cancellable = true)
	private void yoru$noBodies(RenderPass pass, PoseStack ps, float a, float b, float c, MoonPhase phase, float d, float e, CallbackInfo ci) {
		if (InstantSky.active()) ci.cancel();
	}
}
