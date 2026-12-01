package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.NickHider;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
	@Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true)
	private void yoru$nameTag(Entity e, CallbackInfoReturnable<Component> cir) {
		if (NickHider.INSTANCE == null || !NickHider.INSTANCE.isEnabled() || !(e instanceof Player p)) return;
		var mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.player != null && p.getUUID().equals(mc.player.getUUID())) return;
		PlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(p.getUUID()) : null;
		cir.setReturnValue(info != null ? NickHider.INSTANCE.apply(info, cir.getReturnValue()) : NickHider.INSTANCE.fake(p.getUUID()));
	}
}
