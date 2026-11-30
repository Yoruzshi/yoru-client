package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.yoru.client.modules.WeaponChams;
import net.minecraft.world.item.ItemStack;

/** Weapon Chams: held weapons shine. */
@Mixin(ItemStack.class)
public class ItemStackMixin {
	@Inject(method = "hasFoil", at = @At("HEAD"), cancellable = true)
	private void yoru$foil(CallbackInfoReturnable<Boolean> cir) {
		if (WeaponChams.INSTANCE != null && WeaponChams.INSTANCE.shine((ItemStack) (Object) this)) cir.setReturnValue(true);
	}
}
