package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.AntiLeak;
import dev.yoru.client.modules.Friends;
import dev.yoru.client.modules.NickHider;
import dev.yoru.client.modules.TabListMod;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {
	@Inject(method = "decorateName", at = @At("RETURN"), cancellable = true)
	private void yoru$decorateName(PlayerInfo info, MutableComponent name, CallbackInfoReturnable<Component> cir) {
		Component out = cir.getReturnValue();
		if (NickHider.INSTANCE != null) out = NickHider.INSTANCE.apply(info, out);
		if (AntiLeak.INSTANCE != null) out = AntiLeak.INSTANCE.name(info, out);
		if (Friends.INSTANCE != null) out = Friends.INSTANCE.color(info, out);
		if (TabListMod.INSTANCE != null && TabListMod.INSTANCE.isEnabled() && TabListMod.INSTANCE.shortenNames()) out = yoru$shorten(out);
		cir.setReturnValue(out);
	}

	@Unique
	private static Component yoru$shorten(Component c) {
		String s = c.getString();
		int max = TabListMod.INSTANCE.maxLetters();
		return s.length() > max ? Component.literal(s.substring(0, max) + "…") : c;
	}
}
