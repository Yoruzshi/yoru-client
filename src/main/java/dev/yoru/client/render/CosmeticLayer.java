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
		// Never draw full-body cosmetics through the first-person camera: the camera sits inside the player model. This prevents oversized close-up geometry from covering the entire view.
		if (mc.options.getCameraType().isFirstPerson()) return;
		PlayerModel model = getParentModel();
		for (Module m : ModuleManager.MODULES) {
			if (!(m instanceof Cosmetic c) || !c.isEnabled()) continue;
			if (c.part() == Cosmetic.Part.LIMBS) {
				net.minecraft.client.model.geom.ModelPart[] parts = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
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
	}
}
