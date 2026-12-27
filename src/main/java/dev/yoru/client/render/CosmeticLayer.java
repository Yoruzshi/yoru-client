package dev.yoru.client.render;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.yoru.client.module.Cosmetic;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** Draws enabled cosmetics on YOUR player model only. */
public class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	public CosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

	@Override
	public void submit(PoseStack ps, SubmitNodeCollector nodes, int light, AvatarRenderState state, float limbAngle, float limbDistance) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || state.id != mc.player.getId() || state.isInvisible) return;
		PlayerModel model = getParentModel();
		net.minecraft.client.model.geom.ModelPart[] parts = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
		for (Module m : ModuleManager.MODULES) {
			if (!(m instanceof Cosmetic c) || !c.isEnabled()) continue;
			if (c.part() == Cosmetic.Part.LIMBS) {
				for (int i = 0; i < parts.length; i++) {
					final int idx = i;
					ps.pushPose();
					parts[i].translateAndRotate(ps);
					nodes.submitCustomGeometry(ps, RenderTypes.debugFilledBox(), (pose, buf) -> c.limbGeometry(idx, pose, buf, state));
					ps.popPose();
				}
				continue;
			}
			ps.pushPose();
			(c.part() == Cosmetic.Part.HEAD ? model.head : model.body).translateAndRotate(ps);
			nodes.submitCustomGeometry(ps, RenderTypes.debugFilledBox(), (pose, buf) -> c.geometry(pose, buf, state));
			ps.popPose();
		}
		var cs = dev.yoru.client.modules.CharacterSkins.INSTANCE;
		Model4D m4 = cs != null && cs.isEnabled() ? cs.model4d() : null;
		Object rt4 = m4 == null ? null : Model4D.renderType(m4.texture);
		if (m4 != null && rt4 != null) for (int i = 0; i < parts.length; i++) {
			if (!m4.has(i)) continue;
			final int idx = i;
			ps.pushPose();
			parts[i].translateAndRotate(ps);
			nodes.submitCustomGeometry(ps, Model4D.renderType(m4.texture), (pose, buf) -> m4.emit(idx, pose, buf, light));
			ps.popPose();
		}
	}
}
