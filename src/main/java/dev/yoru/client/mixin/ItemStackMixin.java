package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.Knife;
import net.minecraft.world.item.ItemStack;

/** Knife: held weapons shine with the chosen blade finish. */
@Mixin(ItemStack.class)
public class ItemStackMixin {
	@Inject(method = "hasFoil", at = @At("HEAD"), cancellable = true)
	private void yoru$foil(CallbackInfoReturnable<Boolean> cir) {
		if (Knife.INSTANCE != null && Knife.INSTANCE.shine((ItemStack) (Object) this)) cir.setReturnValue(true);
	}
}
