package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;

/** Hides both narrator controls from the Accessibility screen without changing other accessibility settings. */
@Mixin(OptionsSubScreen.class)
public abstract class OptionsSubScreenMixin {
	@Shadow @Final protected Options options;
	@Shadow protected OptionsList list;

	@Inject(method = "addContents", at = @At("TAIL"))
	private void yoru$hideNarratorControls(CallbackInfo ci) {
		if (!((Object) this instanceof AccessibilityOptionsScreen) || list == null) return;

		AbstractWidget narrator = list.findOption(options.narrator());
		if (narrator != null) {
			narrator.visible = false;
			narrator.active = false;
		}

		AbstractWidget narratorHotkey = list.findOption(options.narratorHotkey());
		if (narratorHotkey != null) {
			narratorHotkey.visible = false;
			narratorHotkey.active = false;
		}
	}
}
