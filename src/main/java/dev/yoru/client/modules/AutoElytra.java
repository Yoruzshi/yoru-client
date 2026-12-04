package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

/** Double jump puts the elytra on and opens it; landing puts your best chestplate back. */
public class AutoElytra extends Module {
	private static final String[] RANK = {"netherite", "diamond", "iron", "copper", "golden", "chainmail", "leather"};
	private boolean wasDown;
	private int lastPress = -100, ground, age;

	public AutoElytra() {
		super("Auto Elytra Swap", "Jump twice to put on the elytra and start flying; land and your chestplate goes back on. Singleplayer worlds only.", Category.COMBAT, false);
	}

	@Override public boolean singleplayerOnly() { return true; }

	@Override
	public void onTick() {
		var p = mc.player;
		if (p == null || mc.gameMode == null || mc.gui.screen() != null) return;
		age++;
		boolean down = mc.options.keyJump.isDown(), press = down && !wasDown;
		wasDown = down;
		ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
		boolean wearingWings = chest.has(DataComponents.GLIDER);
		if (p.onGround()) {
			if (++ground == 3 && wearingWings) { int c = find(false); if (c >= 0) swap(c); }
			if (press) lastPress = age;
			return;
		}
		ground = 0;
		if (!press) return;
		boolean dbl = age - lastPress <= 12;
		lastPress = age;
		if (!dbl || p.isFallFlying()) return;
		if (!wearingWings) { int e = find(true); if (e < 0) return; swap(e); }
		if (p.tryToStartFallFlying()) p.connection.send(new ServerboundPlayerCommandPacket(p, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
	}

	/** Inventory index of an elytra, or of the best chestplate. -1 if none. */
	private int find(boolean wings) {
		var items = mc.player.getInventory().getNonEquipmentItems();
		int best = -1, bestRank = 99;
		for (int i = 0; i < items.size(); i++) {
			ItemStack s = items.get(i);
			if (wings) { if (s.has(DataComponents.GLIDER)) return i; continue; }
			var eq = s.get(DataComponents.EQUIPPABLE);
			if (eq == null || eq.slot() != EquipmentSlot.CHEST || s.has(DataComponents.GLIDER)) continue;
			String id = s.getItem().toString();
			int r = RANK.length;
			for (int k = 0; k < RANK.length; k++) if (id.contains(RANK[k])) { r = k; break; }
			if (r < bestRank) { bestRank = r; best = i; }
		}
		return best;
	}

	/** Pick up the item, drop it on the chest slot (6), put what was there back. Same clicks as doing it by hand. */
	private void swap(int inv) {
		int slot = inv < 9 ? 36 + inv : inv, id = mc.player.inventoryMenu.containerId;
		mc.gameMode.handleContainerInput(id, slot, 0, ContainerInput.PICKUP, mc.player);
		mc.gameMode.handleContainerInput(id, 6, 0, ContainerInput.PICKUP, mc.player);
		mc.gameMode.handleContainerInput(id, slot, 0, ContainerInput.PICKUP, mc.player);
	}
}
