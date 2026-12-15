package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.gui.YoruTitleScreen;
import dev.yoru.client.modules.MainMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.NarratorStatus;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

/** Replace vanilla title before it renders and silence narration before screen announcements. */
@Mixin(Gui.class)
public abstract class TitleScreenMixin {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void yoru$replaceVanillaTitleAndDisableNarrator(Screen screen, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options != null && mc.options.narrator().get() != NarratorStatus.OFF) {
            mc.options.narrator().set(NarratorStatus.OFF);
            mc.options.save();
        }
        if (screen instanceof net.minecraft.client.gui.screens.PauseScreen && MainMenu.INSTANCE != null && MainMenu.INSTANCE.isEnabled()) {
            mc.gui.setScreen(new dev.yoru.client.gui.YoruPauseScreen());
            ci.cancel();
            return;
        }
        boolean onboarding = screen != null && screen.getClass().getSimpleName().contains("Onboarding");
        if ((screen instanceof TitleScreen || onboarding) && MainMenu.INSTANCE != null && MainMenu.INSTANCE.isEnabled()) {
            mc.gui.setScreen(new YoruTitleScreen());
            ci.cancel();
        }
    }
}
