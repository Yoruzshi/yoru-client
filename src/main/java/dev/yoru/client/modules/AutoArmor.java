package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

/** Wears the best armor in your inventory: fills empty armor slots and swaps in a better material. */
public class AutoArmor extends Module {
	private static final String[] PIECE = {"_helmet", "_chestplate", "_leggings", "_boots"}; // armor slots 5..8
	private static final String[] TIER = {"leather", "golden", "chainmail", "copper", "iron", "diamond", "netherite"};
	private final Setting.Num delay = add(new Setting.Num("Delay (ticks)", 2, 0, 10, 1));
	private int wait;

	public AutoArmor() {
		super("Auto Armor", "Equips the best armor pieces from your inventory automatically. Made for anarchy servers - many other servers do not allow it.", Category.COMBAT, false);
	}

	private static int rank(ItemStack s, String piece) {
		if (s.isEmpty()) return -1;
		String id = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
		if (!id.endsWith(piece)) return -1;
		for (int i = 0; i < TIER.length; i++) if (id.startsWith(TIER[i] + "_")) return i;
		return -1;
	}

	@Override
	public void onTick() {
		var p = mc.player;
		if (p == null || mc.gameMode == null || mc.gui.screen() != null) return;
		if (wait++ < delay.f()) return;
		var items = p.getInventory().getNonEquipmentItems();
		int id = p.inventoryMenu.containerId;
		for (int part = 0; part < 4; part++) {
			int armorSlot = 5 + part, worn = rank(p.inventoryMenu.getSlot(armorSlot).getItem(), PIECE[part]);
			if (part == 1 && worn < 0 && !p.inventoryMenu.getSlot(armorSlot).getItem().isEmpty()) continue; // elytra or a custom chestplate: leave it
			int best = -1, bestRank = worn;
			for (int i = 0; i < items.size(); i++) {
				int r = rank(items.get(i), PIECE[part]);
				if (r > bestRank) { bestRank = r; best = i; }
			}
			if (best < 0) continue;
			int slot = best < 9 ? 36 + best : best;
			// same clicks as by hand: pick the piece up, drop it on the armor slot, put back what was worn
			mc.gameMode.handleContainerInput(id, slot, 0, ContainerInput.PICKUP, p);
			mc.gameMode.handleContainerInput(id, armorSlot, 0, ContainerInput.PICKUP, p);
			mc.gameMode.handleContainerInput(id, slot, 0, ContainerInput.PICKUP, p);
			wait = 0;
			return;
		}
	}
}
