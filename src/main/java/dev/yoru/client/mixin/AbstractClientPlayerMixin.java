package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.Capes;
import dev.yoru.client.modules.CharacterSkins;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;

/** Gives your own player the selected Yoru cape. */
@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerMixin {
	@Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
	private void yoru$cape(CallbackInfoReturnable<PlayerSkin> cir) {
		if ((Object) this != Minecraft.getInstance().player) return;
		PlayerSkin skin = cir.getReturnValue();
		if (CharacterSkins.INSTANCE != null) skin = CharacterSkins.INSTANCE.apply(skin);
		if (Capes.INSTANCE != null) skin = Capes.INSTANCE.apply(skin);
		cir.setReturnValue(skin);
	}
}
