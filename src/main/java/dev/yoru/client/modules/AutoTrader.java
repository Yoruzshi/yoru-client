package dev.yoru.client.modules;

import dev.yoru.client.mixin.MerchantScreenAccessor;
import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;

/** Click a trade once and it repeats until you run out of items or the villager runs out of stock. */
public class AutoTrader extends Module {
	private final Setting.Num minDelay = add(new Setting.Num("Min delay (ticks)", 2, 1, 20, 1));
	private final Setting.Num maxDelay = add(new Setting.Num("Max delay (ticks)", 4, 1, 20, 1));
	private final Setting.Num maxTrades = add(new Setting.Num("Max trades (0 = no limit)", 0, 0, 64, 1));
	private MerchantScreen screen;
	private boolean armed;
	private int wait, tries, done;

	public AutoTrader() {
		super("Auto Trader", "Pick a trade once and it keeps buying until your items or the villager's stock run out. Singleplayer worlds only.", Category.COMBAT, false);
	}

	@Override public boolean singleplayerOnly() { return true; }

	@Override
	public void onTick() {
		if (!(mc.gui.screen() instanceof MerchantScreen ms) || mc.player == null || mc.gameMode == null) { screen = null; return; }
		if (ms != screen) { screen = ms; armed = false; tries = 0; done = 0; }
		MerchantMenu menu = ms.getMenu();
		boolean result = !menu.getSlot(2).getItem().isEmpty();
		if (!armed) { armed = result; return; } // waits until you pick a trade yourself
		if (--wait > 0) return;
		int lo = Math.min(minDelay.i(), maxDelay.i()), hi = Math.max(minDelay.i(), maxDelay.i());
		wait = lo + java.util.concurrent.ThreadLocalRandom.current().nextInt(hi - lo + 1);
		int idx = ((MerchantScreenAccessor) ms).yoru$shopItem();
		if (idx < 0 || idx >= menu.getOffers().size() || menu.getOffers().get(idx).isOutOfStock()) { armed = false; return; }
		if (result) {
			mc.gameMode.handleContainerInput(menu.containerId, 2, 0, ContainerInput.QUICK_MOVE, mc.player);
			tries = 0;
			if (maxTrades.i() > 0 && ++done >= maxTrades.i()) armed = false;
		} else {
			((MerchantScreenAccessor) ms).yoru$select(idx); // refill the payment slots from your inventory
			if (++tries > 5) armed = false; // nothing left to pay with
		}
	}
}
