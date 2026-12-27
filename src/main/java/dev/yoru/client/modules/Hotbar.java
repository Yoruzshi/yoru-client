package dev.yoru.client.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/** Hotbar and block-click helpers shared by the crystal and anchor modules. */
final class Hotbar {
	private Hotbar() {}

	/** Hotbar slot (0-8) of the first stack matching, or -1. */
	static int find(Predicate<ItemStack> f) {
		var inv = Minecraft.getInstance().player.getInventory();
		for (int i = 0; i < 9; i++) if (f.test(inv.getItem(i))) return i;
		return -1;
	}

	static void select(int slot) { Minecraft.getInstance().player.getInventory().setSelectedSlot(slot); }

	static void look(Vec3 to) {
		var p = Minecraft.getInstance().player;
		Vec3 e = p.getEyePosition();
		double dx = to.x - e.x, dy = to.y - e.y, dz = to.z - e.z, h = Math.sqrt(dx * dx + dz * dz);
		p.setYRot((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90));
		p.setXRot((float) -Math.toDegrees(Math.atan2(dy, h)));
	}

	/** Right-clicks the given face of a block with the main hand, turning towards it first (servers check where you look). */
	static void click(BlockPos b, Direction face) {
		var mc = Minecraft.getInstance();
		Vec3 hit = Vec3.atCenterOf(b).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
		look(hit);
		mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, b, false));
	}
}
