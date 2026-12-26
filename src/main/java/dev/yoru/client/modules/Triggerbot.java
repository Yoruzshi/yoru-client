package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Attacks the moment your crosshair is on a target and the weapon is charged - you still aim. */
public class Triggerbot extends Module {
	private final Setting.Num charge = add(new Setting.Num("Charge %", 100, 50, 100, 5));
	private final Setting.Bool players = add(new Setting.Bool("Players", true));
	private final Setting.Bool mobs = add(new Setting.Bool("Mobs", true));

	public Triggerbot() {
		super("Triggerbot", "Hits whatever your crosshair is on once the weapon is charged. You aim, it clicks. Most servers ban this - use only where it is allowed.", Category.COMBAT, false);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null || !mc.player.isAlive()) return;
		if (!(mc.crosshairPickEntity instanceof LivingEntity le) || !le.isAlive() || le.isInvulnerable()) return;
		if (le instanceof Player ? !players.value : !mobs.value) return;
		if (mc.player.getAttackStrengthScale(0.5f) < charge.f() / 100f) return;
		KeyMapping.click(KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack));
	}
}
