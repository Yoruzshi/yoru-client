package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.NoBreakSound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;

/** No Break Sound: block sounds are named block.<material>.break / .place, so they can be recognised by id. */
@Mixin(SoundManager.class)
public class SoundManagerMixin {
	@Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;", at = @At("HEAD"), cancellable = true)
	private void yoru$mute(SoundInstance s, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
		NoBreakSound m = NoBreakSound.INSTANCE;
		if (m == null || !m.isEnabled()) return;
		String id = s.getIdentifier().getPath();
		if (id.startsWith("block.") && (id.endsWith(".break") || (m.placing.value && id.endsWith(".place")))) cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
	}
}
