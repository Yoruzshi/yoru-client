package dev.yoru.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.client.gui.screens.inventory.MerchantScreen;

/** Auto Trader: the selected trade and the vanilla "fill the payment slots" action. */
@Mixin(MerchantScreen.class)
public interface MerchantScreenAccessor {
	// 26.4 renamed shopItem to selectedOfferIndex and folded postButtonClick's job into private selectTrade(int),
	// which re-filling-from-inventory behavior we actually want when re-invoked with the already-selected index.
	@Accessor("selectedOfferIndex")
	int yoru$shopItem();

	@Invoker("selectTrade")
	void yoru$select(int index);
}
