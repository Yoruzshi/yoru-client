package dev.yoru.client.mixin;

import java.util.function.IntSupplier;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.yoru.client.gui.YoruLoadingRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces the Mojang reload logo while leaving its real progress and fade lifecycle intact. */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
    @Shadow private long fadeInStart;
    @Shadow private long fadeOutStart;

    @Redirect(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V"))
    private void yoru$replaceMojangLogo(GuiGraphicsExtractor graphics, RenderPipeline pipeline,
            Identifier texture, int x, int y, float u, float v,
            int width, int height, int textureWidth, int textureHeight,
            int extraWidth, int extraHeight, int color) {
        if (!texture.equals(LoadingOverlay.MOJANG_STUDIOS_LOGO_LOCATION)) {
            graphics.blit(pipeline, texture, x, y, u, v, width, height,
                    textureWidth, textureHeight, extraWidth, extraHeight, color);
        }
    }

    @Redirect(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Ljava/util/function/IntSupplier;getAsInt()I"))
    private int yoru$useDarkYoruBackground(IntSupplier original) {
        return 0xFF08020D;
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void yoru$drawGeassLoading(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
            float partialTick, CallbackInfo ci) {
        long now = Util.getMillis();
        float fade = 1f;
        if (fadeInStart > 0) fade = Math.min(1f, (now - fadeInStart) / (float) LoadingOverlay.FADE_IN_TIME);
        if (fadeOutStart > 0) fade = Math.max(0f, 1f - (now - fadeOutStart) / (float) LoadingOverlay.FADE_OUT_TIME);
        YoruLoadingRenderer.drawEye(graphics, now, fade);
    }
}
