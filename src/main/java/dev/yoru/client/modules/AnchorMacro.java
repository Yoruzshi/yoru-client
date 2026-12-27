package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** You place the anchor; hold right-click on it and the macro charges it, swaps off the glowstone and sets it off. */
public class AnchorMacro extends Module {
	private final Setting.Num delay = add(new Setting.Num("Delay (ticks)", 1, 0, 6, 1));
	private int wait;

	public AnchorMacro() {
		super("Anchor Macro", "Hold right-click on a respawn anchor: it charges it with glowstone, then switches slot and detonates it. Needs glowstone in your hotbar and does nothing in the Nether. Made for anarchy - most servers ban this.", Category.COMBAT, false);
	}

	@Override
	public void onTick() {
		var p = mc.player;
		if (p == null || mc.level == null || mc.gameMode == null || mc.gui.screen() != null || !p.isAlive() || mc.level.dimension() == Level.NETHER) return;
		if (!mc.options.keyUse.isDown() || !(mc.hitResult instanceof BlockHitResult h) || h.getType() != HitResult.Type.BLOCK) return;
		if (!mc.level.getBlockState(h.getBlockPos()).is(Blocks.RESPAWN_ANCHOR)) return;
		if (wait++ < delay.i()) return;
		if (AutoAnchor.step(h.getBlockPos(), 0)) wait = 0;
	}
}
