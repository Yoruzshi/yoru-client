package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.CleanWater;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;

/** Clean Water: edits the fog values after the game computes them, before they are uploaded to the GPU. */
@Mixin(FogRenderer.class)
public class FogRendererMixin {
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void yoru$clean(CallbackInfoReturnable<FogData> cir) {
		CleanWater m = CleanWater.INSTANCE;
		FogData d = cir.getReturnValue();
		if (m == null || !m.isEnabled() || d == null) return;
		var p = Minecraft.getInstance().player;
		boolean wet = p != null && p.isUnderWater();
		if (wet ? m.waterFog.value : m.distanceFog.value) {
			// shortcut: fog is pushed to 100k blocks instead of switched off, since the fog UBO has no off flag; fine for any render distance
			d.environmentalStart = 99000f; d.environmentalEnd = 100000f;
			d.renderDistanceStart = 99000f; d.renderDistanceEnd = 100000f;
			d.skyEnd = 100000f; d.cloudEnd = 100000f;
		}
		if (wet && m.clearColor.value) d.color.set(0.22f, 0.5f, 0.92f, 1f);
	}
}
