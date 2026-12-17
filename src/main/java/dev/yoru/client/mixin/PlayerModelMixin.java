package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import dev.yoru.client.modules.Headless;
import dev.yoru.client.modules.KorbloxLegs;
import dev.yoru.client.modules.SkeletonChams;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Headless cosmetic: fully hides the head model (not just something drawn over it) for your own player only. */
@Mixin(PlayerModel.class)
public class PlayerModelMixin {
	// head/hat are declared on the HumanoidModel superclass, not PlayerModel itself, but they're public final
	// fields, so plain Java field access works here - @Shadow would need to target HumanoidModel instead.
	@Inject(method = "setupAnim", at = @At("TAIL"))
	private void yoru$headless(AvatarRenderState state, CallbackInfo ci) {
		PlayerModel self = (PlayerModel) (Object) this;
		var player = Minecraft.getInstance().player;
		boolean own = player != null && state.id == player.getId();
		// the model instance is shared by every player, so every part is set on every pass; setting it only
		// while enabled left the head hidden forever after turning Headless off
		boolean noHead = own && Headless.INSTANCE != null && Headless.INSTANCE.isEnabled();
		boolean sk = own && SkeletonChams.INSTANCE != null && SkeletonChams.INSTANCE.isEnabled() && SkeletonChams.INSTANCE.hideSkin.value;
		int peg = own && KorbloxLegs.INSTANCE != null && KorbloxLegs.INSTANCE.isEnabled() ? KorbloxLegs.INSTANCE.legPart() : -1;
		self.head.visible = !(noHead || sk);
		self.hat.visible = !(noHead || sk) && state.showHat;
		self.body.visible = !sk;
		self.jacket.visible = !sk && state.showJacket;
		self.rightArm.visible = !sk;
		self.leftArm.visible = !sk;
		self.rightSleeve.visible = !sk && state.showRightSleeve;
		self.leftSleeve.visible = !sk && state.showLeftSleeve;
		self.rightLeg.visible = !sk && peg != 4;
		self.leftLeg.visible = !sk && peg != 5;
		self.rightPants.visible = !sk && peg != 4 && state.showRightPants;
		self.leftPants.visible = !sk && peg != 5 && state.showLeftPants;
	}
}
