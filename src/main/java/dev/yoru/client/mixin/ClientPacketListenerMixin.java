package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.modules.Velocity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
	@Inject(method = "handleSetEntityMotion", at = @At("HEAD"), cancellable = true, require = 0)
	private void yoru$velocity(ClientboundSetEntityMotionPacket packet, CallbackInfo ci) {
		var p = Minecraft.getInstance().player;
		if (p != null && Velocity.INSTANCE != null && Velocity.INSTANCE.isEnabled() && packet.id() == p.getId()) ci.cancel();
	}
}
