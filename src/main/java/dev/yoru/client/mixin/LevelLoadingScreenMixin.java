package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.gui.screens.LevelLoadingScreen;

/**
 * Keep the vanilla world-loading screen silent as well. Its progress narration
 * is not part of Yoru's loading presentation and must never enable the narrator.
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void yoru$keepWorldLoadingSilent(CallbackInfo ci) {
        silenceNarrator();
    }

    @Inject(method = "onClose", at = @At("HEAD"))
    private void yoru$keepWorldReadySilent(CallbackInfo ci) {
        silenceNarrator();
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
