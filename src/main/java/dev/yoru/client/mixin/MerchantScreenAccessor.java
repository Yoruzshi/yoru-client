package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.client.gui.screens.inventory.MerchantScreen;

/** Auto Trader: the selected trade and the vanilla "fill the payment slots" action. */
@Mixin(MerchantScreen.class)
public interface MerchantScreenAccessor {
	@Accessor("shopItem")
	int yoru$shopItem();

	@Invoker("postButtonClick")
	void yoru$select();
}
