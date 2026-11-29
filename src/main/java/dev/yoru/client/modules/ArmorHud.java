package dev.yoru.client.modules;

import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class ArmorHud extends HudModule {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
	private final Setting.Bool durability = add(new Setting.Bool("Durability", true));

	public ArmorHud() { super("Armor HUD", "Your armor and held item with their durability, always in view.", true, 0.99, 0.95); }

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		w = 18 * SLOTS.length + 8;
		h = durability.value ? 30 : 22;
		if (mc.player == null) return;
		boolean any = false;
		for (EquipmentSlot sl : SLOTS) any |= !mc.player.getItemBySlot(sl).isEmpty();
		if (!any && !editor) return; // no empty box when nothing is equipped
		Hud.pill(g, 0, 0, w, h);
		for (int i = 0; i < SLOTS.length; i++) {
			ItemStack st = mc.player.getItemBySlot(SLOTS[i]);
			if (st.isEmpty()) continue;
			int x = 4 + i * 18;
			g.item(st, x + 1, 3);
			if (durability.value && st.isDamageableItem()) {
				int left = st.getMaxDamage() - st.getDamageValue();
				float pct = left / (float) st.getMaxDamage();
				int col = java.awt.Color.HSBtoRGB(pct / 3f, 0.8f, 1f) | 0xFF000000;
				String s = String.valueOf(left);
				g.pose().pushMatrix();
				g.pose().translate(x + 9, 21);
				g.pose().scale(0.6f);
				g.centeredText(mc.font, s, 0, 0, col);
				g.pose().popMatrix();
			}
		}
	}
}
