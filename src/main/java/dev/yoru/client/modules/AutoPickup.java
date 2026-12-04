package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Blocks you mine go straight into your inventory instead of dropping (singleplayer: drops belong to the server). */
public class AutoPickup extends Module {
	public static AutoPickup INSTANCE;

	public AutoPickup() {
		super("Auto Pickup", "Blocks you break go straight into your inventory. If it is full they drop like normal. Singleplayer worlds only.", Category.COMBAT, false);
		INSTANCE = this;
	}

	@Override public boolean singleplayerOnly() { return true; }

	/** Server thread: puts the drop in your inventory when you are mining next to it. True if all of it fit. */
	public static boolean take(Level level, BlockPos pos, ItemStack stack) {
		if (INSTANCE == null || !INSTANCE.isEnabled() || !(level instanceof ServerLevel sl) || stack.isEmpty()) return false;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !mc.options.keyAttack.isDown()) return false; // only drops from blocks you are breaking
		ServerPlayer sp = sl.getServer().getPlayerList().getPlayer(mc.player.getUUID());
		if (sp == null || sp.level() != sl || sp.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64) return false;
		sp.getInventory().add(stack); // shrinks the stack by what fit
		return stack.isEmpty();
	}
}
