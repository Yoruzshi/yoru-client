package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Hold blocks and walk: a block is placed under your feet whenever there is air there. */
public class Scaffold extends Module {
	public Scaffold() {
		super("Scaffold", "Places the block you are holding under your feet as you walk, so you can bridge without looking down. Most servers ban this - use only where it is allowed.", Category.WORLD, false);
	}

	@Override
	public void onTick() {
		var p = mc.player;
		if (p == null || mc.level == null || mc.gameMode == null || mc.gui.screen() != null) return;
		InteractionHand hand = p.getMainHandItem().getItem() instanceof BlockItem ? InteractionHand.MAIN_HAND : p.getOffhandItem().getItem() instanceof BlockItem ? InteractionHand.OFF_HAND : null;
		if (hand == null) return;
		BlockPos below = p.blockPosition().below();
		if (!mc.level.getBlockState(below).canBeReplaced()) return;
		for (Direction d : new Direction[] {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
			BlockPos n = below.relative(d);
			if (mc.level.getBlockState(n).canBeReplaced()) continue;
			Direction face = d.getOpposite();
			mc.gameMode.useItemOn(p, hand, new BlockHitResult(Vec3.atCenterOf(n).relative(face, 0.5), face, n, false));
			mc.getConnection().send(new net.minecraft.network.protocol.game.ServerboundSwingPacket(hand));
			return;
		}
	}
}
