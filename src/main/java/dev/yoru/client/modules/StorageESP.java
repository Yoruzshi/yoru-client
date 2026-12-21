package dev.yoru.client.modules;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Esp2D;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.phys.AABB;

/** Scans around you for chests, barrels, shulkers, furnaces and hoppers and boxes them through walls. Same scan pattern as Ancient Debris ESP. */
public class StorageESP extends Module implements Esp2D.Overlay {
	private final Setting.Color color = add(new Setting.Color("Color", 0.13f, false));
	private final Setting.Num range = add(new Setting.Num("Range", 32, 8, 64, 1));

	private final Setting.Num width = add(new Setting.Num("Line width", 1, 1, 3, 1));
	private final Setting.Bool chestsOnly = add(new Setting.Bool("Chests only", true));
	private final Setting.Bool tracer = add(new Setting.Bool("Tracer line", true));

	private volatile List<BlockPos> hits = List.of();
	private int timer;

	public StorageESP() { super("Storage ESP", "Scans nearby loaded chunks and boxes any chests, barrels, shulkers, furnaces and hoppers, through walls.", Category.COMBAT, false); }

	@Override
	public void onDisable() { hits = List.of(); }

	@Override
	public void onTick() {
		if (mc.level == null || mc.player == null || timer++ % 40 != 0) return;
		int r = range.i();
		int px = mc.player.getBlockX(), py = mc.player.getBlockY(), pz = mc.player.getBlockZ();
		List<BlockPos> found = new ArrayList<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int y0 = Math.max(mc.level.getMinY(), py - r), y1 = Math.min(mc.level.getMaxY() - 1, py + r);
		for (int x = px - r; x <= px + r && found.size() < 400; x++)
			for (int z = pz - r; z <= pz + r && found.size() < 400; z++) {
				if (!mc.level.hasChunk(x >> 4, z >> 4)) continue;
				for (int y = y0; y <= y1 && found.size() < 400; y++) {
					pos.set(x, y, z);
					if (isStorage(mc.level.getBlockEntity(pos), chestsOnly.value)) found.add(pos.immutable());
				}
			}
		hits = found;
	}

	private static boolean isStorage(BlockEntity be, boolean chestsOnly) {
		if (chestsOnly) return be instanceof ChestBlockEntity; // includes trapped chests; ender chests are a different class
		// barrels have no dedicated BlockEntity subclass (just BlockEntity + Container), so Container alone catches them too
		return be instanceof ChestBlockEntity || be instanceof ShulkerBoxBlockEntity
				|| be instanceof AbstractFurnaceBlockEntity || be instanceof HopperBlockEntity || be instanceof DispenserBlockEntity
				|| (be instanceof net.minecraft.world.Container && !(be instanceof net.minecraft.world.level.block.entity.EnderChestBlockEntity));
	}

	@Override
	public void draw2D(GuiGraphicsExtractor g) {
		int c = 0xFF000000 | (color.rgb(255, 0) & 0xFFFFFF), th = width.i();
		for (BlockPos p : hits) {
			AABB box = new AABB(p).inflate(0.01);
			Esp2D.box(g, box, c, th);
			Vec3 mid = box.getCenter();
			if (tracer.value) Esp2D.tracer(g, mid, c & 0xB0FFFFFF, 1);
			Esp2D.label(g, new Vec3(mid.x, box.maxY + 0.3, mid.z), "%s %dm".formatted(mc.level.getBlockState(p).getBlock().getName().getString(), (int) mid.distanceTo(mc.player.position())), c);
		}
	}
}
