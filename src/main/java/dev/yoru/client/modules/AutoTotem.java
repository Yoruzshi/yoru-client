package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;

/** Keeps a totem of undying in your off hand: whenever it is empty (after a pop) the next totem in your inventory moves in. */
public class AutoTotem extends Module {
	private final Setting.Num delay = add(new Setting.Num("Delay (ticks)", 1, 0, 10, 1));
	private int wait;

	public AutoTotem() {
		super("Auto Totem", "Puts a totem of undying back in your off hand the moment it pops. Made for anarchy servers - many other servers do not allow it.", Category.COMBAT, false);
	}

	@Override
	public void onTick() {
		var p = mc.player;
		if (p == null || mc.gameMode == null || mc.gui.screen() != null) return;
		if (p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) { wait = 0; return; }
		if (wait++ < delay.f()) return;
		var items = p.getInventory().getNonEquipmentItems();
		for (int i = 0; i < items.size(); i++) {
			if (!items.get(i).is(Items.TOTEM_OF_UNDYING)) continue;
			// same clicks as by hand: pick the totem up, drop it on the off-hand slot (45), put back whatever was there
			int slot = i < 9 ? 36 + i : i, id = p.inventoryMenu.containerId;
			mc.gameMode.handleContainerInput(id, slot, 0, ContainerInput.PICKUP, p);
			mc.gameMode.handleContainerInput(id, 45, 0, ContainerInput.PICKUP, p);
			mc.gameMode.handleContainerInput(id, slot, 0, ContainerInput.PICKUP, p);
			wait = 0;
			return;
		}
	}
}
