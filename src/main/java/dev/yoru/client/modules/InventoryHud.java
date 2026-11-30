package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Hud;
import dev.yoru.client.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Your main inventory (the 27 slots above the hotbar) on screen without opening it. Totems glow gold. */
public class InventoryHud extends HudModule {
	private final Setting.Bool hotbar = add(new Setting.Bool("Include hotbar", false));
	private final Setting.Bool totems = add(new Setting.Bool("Highlight totems", true));
	private final Setting.Bool background = add(new Setting.Bool("Background", true));

	public InventoryHud() {
		super("Inventory HUD", "See every item in your inventory without opening it. Totems glow so you always know how many you have left.", Category.COMBAT, false, 0.99, 0.78);
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		int rows = hotbar.value ? 4 : 3;
		w = 9 * 18 + 6;
		h = rows * 18 + 6;
		if (mc.player == null) return;
		if (background.value) Hud.pill(g, 0, 0, w, h);
		var inv = mc.player.getInventory();
		long now = System.currentTimeMillis();
		for (int r = 0; r < rows; r++) for (int c = 0; c < 9; c++) {
			int slot = r < 3 ? 9 + r * 9 + c : c; // rows 1-3 are the main inventory, row 4 the hotbar
			int x = 3 + c * 18, y = 3 + r * 18 + (r == 3 ? 2 : 0);
			g.fill(x, y, x + 18, y + 18, 0x28000000);
			ItemStack st = inv.getItem(slot);
			if (st.isEmpty()) continue;
			if (totems.value && st.is(Items.TOTEM_OF_UNDYING)) {
				int a = 90 + (int) (50 * Math.sin(now / 300.0));
				Render.round(g, x, y, x + 18, y + 18, 3, Render.alpha(0xFFC83A, a));
			}
			g.item(st, x + 1, y + 1);
			g.itemDecorations(mc.font, st, x + 1, y + 1);
		}
	}
}
