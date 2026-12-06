package dev.yoru.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.yoru.client.module.ModuleManager;
import dev.yoru.client.modules.SkeletonChams;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.UvMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Suppresses only the local player's base skin model while Skeleton is enabled.
 * Render layers continue normally, so Yoru's anatomical geometry stays attached
 * to the same animated PlayerModel and disabling Skeleton restores the skin.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	@Redirect(
			method = "submit",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/UvMapping;I)V"
			)
	)
	private void yoru$hideLocalSkin(SubmitNodeCollector collector, Model<?> model, Object state,
			PoseStack poses, RenderType renderType, int light, int overlay, int tint,
			UvMapping uv, int outlineColor) {
		Minecraft mc = Minecraft.getInstance();
		if (model instanceof PlayerModel && state instanceof AvatarRenderState avatar
				&& mc.player != null && avatar.id == mc.player.getId()
				&& ModuleManager.MODULES.stream().anyMatch(m -> m instanceof SkeletonChams && m.isEnabled())) {
			// Keep the real player skin visible at 30% opacity (70% transparent).
			// The translucent pass lets the anatomical Skeleton remain visible through it.
			var skinTexture = avatar.skin.body().texturePath();
			collector.submitModel((Model<Object>) (Model<?>) model, state, poses,
					RenderTypes.entityTranslucentCull(skinTexture), light, overlay, 0x4DFFFFFF, uv, outlineColor);
			return;
		}
		collector.submitModel((Model<Object>) (Model<?>) model, state, poses, renderType, light, overlay, tint, uv, outlineColor);
	}
}
