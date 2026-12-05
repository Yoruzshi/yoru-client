package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.util.Util;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import dev.yoru.client.gui.YoruLoadingRenderer;

/**
 * Keep the vanilla world-loading screen silent as well. Its progress narration
 * is not part of Yoru's loading presentation and must never enable the narrator.
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void yoru$replaceWorldLoadingBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
            float partialTick, CallbackInfo ci) {
        long now = Util.getMillis();
        YoruLoadingRenderer.drawBackground(graphics, now);
        YoruLoadingRenderer.drawEye(graphics, now, 1f, false);
        ci.cancel();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void yoru$keepWorldLoadingSilent(CallbackInfo ci) {
        silenceNarrator();
    }

    @Inject(method = "onClose", at = @At("HEAD"))
    private void yoru$keepWorldReadySilent(CallbackInfo ci) {
        silenceNarrator();
    }

    @Redirect(method = "onClose", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/GameNarrator;saySystemNow(Lnet/minecraft/network/chat/Component;)V"))
    private void yoru$blockReadyAnnouncement(GameNarrator narrator, Component message) {
        // Do not announce "ready to play" through the narrator, even if another mod toggles it.
    }

    private static void silenceNarrator() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null) return;

        boolean changed = false;
        if (mc.options.narrator().get() != NarratorStatus.OFF) {
            mc.options.narrator().set(NarratorStatus.OFF);
            changed = true;
        }
        if (mc.options.narratorHotkey().get()) {
            mc.options.narratorHotkey().set(false);
            changed = true;
        }
        if (changed) mc.options.save();
    }
}
