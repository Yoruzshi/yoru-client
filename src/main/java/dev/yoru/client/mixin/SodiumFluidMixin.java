package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.modules.CleanWater;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FluidState;

/**
 * Clean Water on Sodium (it replaces the vanilla fluid renderer): lowers the alpha of the water's vertex colors after Sodium computes them.
 * shortcut: only Sodium's renderer is handled (the pack always ships Sodium); vanilla's renderer keeps the normal surface.
 */
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.pipeline.DefaultFluidRenderer", remap = false)
public class SodiumFluidMixin {
	@Shadow @Final private int[] quadColors;

	@Inject(method = "updateQuad", at = @At("RETURN"), require = 0, remap = false)
	private void yoru$clearSurface(@Coerce Object quad, @Coerce Object slice, BlockPos pos, @Coerce Object light, Direction dir, @Coerce Object facing,
			float shade, @Coerce Object colors, FluidState fluid, CallbackInfo ci) {
		CleanWater m = CleanWater.INSTANCE;
		if (m == null || !fluid.is(FluidTags.WATER)) return;
		float k = m.surfaceAlpha();
		if (k >= 1f) return;
		for (int i = 0; i < 4; i++) {
			int c = quadColors[i];
			quadColors[i] = (c & 0x00FFFFFF) | (Math.round((c >>> 24) * k) << 24); // ABGR: alpha is the top byte
		}
	}
}
