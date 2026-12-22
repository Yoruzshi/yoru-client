package dev.yoru.client.mixin;

import dev.yoru.client.modules.Fullbright;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
public class OptionsSaveMixin {
	@Inject(method = "save", at = @At("HEAD")) private void yoru$pre(CallbackInfo ci) { if (Fullbright.INSTANCE != null) Fullbright.INSTANCE.beforeSave(); }
	@Inject(method = "save", at = @At("RETURN")) private void yoru$post(CallbackInfo ci) { if (Fullbright.INSTANCE != null) Fullbright.INSTANCE.afterSave(); }
}
