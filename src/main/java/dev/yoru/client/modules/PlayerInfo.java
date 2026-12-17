package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Esp2D;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Over each other player: armor + held item, health, distance and ping, drawn through walls (screen overlay). */
public class PlayerInfo extends Module implements Esp2D.Overlay {
	private final Setting.Num range = add(new Setting.Num("Range", 64, 8, 128, 4));
	private final Setting.Bool armor = add(new Setting.Bool("Armor & item", true));
	private final Setting.Bool health = add(new Setting.Bool("Health", true));
	private final Setting.Bool distance = add(new Setting.Bool("Distance", true));
	private final Setting.Bool ping = add(new Setting.Bool("Ping", true));
	private final Setting.Bool box = add(new Setting.Bool("Box", true));

	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	public PlayerInfo() { super("Player Info", "Shows other players' armor, health, distance and ping above them, through walls.", Category.COMBAT, false); }

	@Override
	public void draw2D(GuiGraphicsExtractor g) {
		var font = mc.font;
		for (Player p : mc.level.players()) {
			if (p == mc.player || p.isSpectator()) continue;
			double d = p.distanceTo(mc.player);
			if (d > range.value) continue;
			if (box.value) Esp2D.box(g, p.getBoundingBox(), 0xFFFFFFFF, 1);
			double[] s = Esp2D.project(g, new Vec3(p.getX(), p.getBoundingBox().maxY + 0.45, p.getZ()));
			if (s == null) continue;
			int x = (int) s[0], y = (int) s[1];
			StringBuilder t = new StringBuilder();
			int hp = Math.round(p.getHealth() + p.getAbsorptionAmount());
			if (health.value) t.append(hp).append(" HP");
			if (distance.value) t.append(t.isEmpty() ? "" : " · ").append((int) d).append("m");
			var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
			if (ping.value && info != null) t.append(t.isEmpty() ? "" : " · ").append(info.getLatency()).append("ms");
			if (!t.isEmpty()) {
				int col = !health.value ? 0xFFFFFFFF : hp > 14 ? 0xFF55FF55 : hp > 8 ? 0xFFFFFF55 : 0xFFFF5555;
				g.text(font, t.toString(), x - font.width(t.toString()) / 2, y, col);
			}
			if (armor.value) {
				float sc = 0.6f; int step = 10;
				int x0 = x - step * SLOTS.length / 2;
				for (int i = 0; i < SLOTS.length; i++) {
					ItemStack it = p.getItemBySlot(SLOTS[i]);
					if (it.isEmpty()) continue;
					g.pose().pushMatrix();
					g.pose().translate(x0 + i * step, y - 12);
					g.pose().scale(sc, sc);
					g.item(it, 0, 0);
					g.pose().popMatrix();
				}
			}
		}
	}
}
