package dev.yoru.client.modules;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.HudModule;
import dev.yoru.client.module.Setting;
import dev.yoru.client.util.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;

/** Counts nearby chests, furnaces, hoppers, shulkers and spawners and lists the totals on the HUD. Rescans like Storage ESP. */
public class BlockEntityDebug extends HudModule {
	private final Setting.Num range = add(new Setting.Num("Range", 16, 8, 24, 1));
	private final Map<String, Integer> counts = new LinkedHashMap<>();
	private int timer;

	public BlockEntityDebug() { super("Block Entity Debug", "Lists how many chests, furnaces, hoppers, shulkers and spawners are loaded around you.", Category.HUD, false, 0.01, 0.55); }

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || timer++ % 40 != 0) return;
		int r = range.i();
		int px = mc.player.getBlockX(), py = mc.player.getBlockY(), pz = mc.player.getBlockZ();
		Map<String, Integer> found = new LinkedHashMap<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int y0 = Math.max(mc.level.getMinY(), py - r), y1 = Math.min(mc.level.getMaxY() - 1, py + r);
		int scanned = 0, cap = 60000;
		for (int x = px - r; x <= px + r && scanned < cap; x++)
			for (int z = pz - r; z <= pz + r && scanned < cap; z++) {
				if (!mc.level.hasChunk(x >> 4, z >> 4)) continue;
				for (int y = y0; y <= y1 && scanned < cap; y++, scanned++) {
					pos.set(x, y, z);
					String name = label(mc.level.getBlockEntity(pos));
					if (name != null) found.merge(name, 1, Integer::sum);
				}
			}
		counts.clear();
		counts.putAll(found);
	}

	private static String label(BlockEntity be) {
		if (be instanceof ChestBlockEntity) return "Chests";
		if (be instanceof ShulkerBoxBlockEntity) return "Shulkers";
		if (be instanceof AbstractFurnaceBlockEntity) return "Furnaces";
		if (be instanceof HopperBlockEntity) return "Hoppers";
		if (be instanceof SpawnerBlockEntity) return "Spawners";
		return null;
	}

	@Override
	public void draw(GuiGraphicsExtractor g, boolean editor) {
		Map<String, Integer> show = counts.isEmpty() && editor ? Map.of("Chests", 4, "Spawners", 1) : counts;
		if (show.isEmpty()) { w = 90; h = 14; return; }
		w = 90;
		for (var en : show.entrySet()) w = Math.max(w, Hud.width(en.getKey() + " ▷ " + en.getValue()) + 12);
		h = 4 + show.size() * 10;
		g.fill(0, 0, w, h, 0x90000000);
		g.fill(0, 0, 1, h, HudTheme.INSTANCE.accent(255, 0));
		int y = 2;
		for (var en : show.entrySet()) {
			String name = en.getKey(), arrow = " ▷ ", n = String.valueOf(en.getValue());
			Hud.text(g, name, 5, y, 0xFFE8E8E8);
			Hud.text(g, arrow, 5 + Hud.width(name), y, 0xFF9A9AA6);
			Hud.text(g, n, 5 + Hud.width(name + arrow), y, 0xFFFFD84A);
			y += 10;
		}
	}
}
