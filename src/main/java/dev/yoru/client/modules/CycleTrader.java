package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Villager reroll: look at the lectern next to a fresh librarian and turn it on. It breaks and replaces the lectern
 * and checks the trades until the enchanted book you want shows up at your price.
 */
public class CycleTrader extends Module {
	private static final String[] ENCHANTS = {"Mending", "Unbreaking", "Efficiency", "Sharpness", "Protection", "Fortune", "Looting", "Silk Touch",
			"Feather Falling", "Power", "Infinity", "Frost Walker", "Soul Speed", "Swift Sneak", "Thorns", "Respiration", "Depth Strider", "Any"};
	private final Setting.Mode want = add(new Setting.Mode("Enchantment", 0, ENCHANTS));
	private final Setting.Bool maxLevel = add(new Setting.Bool("Max level only", true));
	private final Setting.Num minLevel = add(new Setting.Num("Min enchant level", 1, 1, 5, 1)); // used when "Max level only" is off
	private final Setting.Num minPrice = add(new Setting.Num("Min emeralds", 1, 1, 64, 1));
	private final Setting.Num price = add(new Setting.Num("Max emeralds", 24, 1, 64, 1));
	private final Setting.Bool useAxe = add(new Setting.Bool("Break with axe", true));
	private enum Step { BREAK, PLACE, SETTLE, OPEN, CHECK }
	private Step step;
	private BlockPos lectern;
	private int timer, tries, rolls;

	public CycleTrader() {
		super("Cycle Trader", "Rerolls a librarian until it sells the book you want: look at its lectern (spare lectern, and an axe if you have one, in your hotbar) and turn this on. Set the enchant level and emerald range in its options. Singleplayer worlds only.", Category.COMBAT, false);
	}

	@Override public boolean singleplayerOnly() { return true; }

	@Override
	public void onEnable() {
		lectern = null; rolls = 0;
		if (mc.hitResult instanceof BlockHitResult bh && mc.hitResult.getType() == HitResult.Type.BLOCK && mc.level != null && mc.level.getBlockState(bh.getBlockPos()).is(Blocks.LECTERN)) {
			lectern = bh.getBlockPos();
			step = Step.BREAK; timer = 0;
		} else {
			say("Look at the villager's lectern, then turn Cycle Trader on.");
			setEnabled(false);
		}
	}

	@Override
	public void onDisable() { if (mc.gameMode != null) mc.gameMode.stopDestroyBlock(); }

	@Override
	public void onTick() {
		if (lectern == null || mc.player == null || mc.level == null || mc.gameMode == null) return;
		timer++;
		switch (step) {
			case BREAK -> {
				if (mc.gui.screen() != null) mc.player.closeContainer();
				if (mc.level.getBlockState(lectern).isAir()) { step = Step.PLACE; timer = 0; return; }
				if (useAxe.value) { int axe = axeSlot(); if (axe >= 0) mc.player.getInventory().setSelectedSlot(axe); } // a lectern is wood: an axe breaks it far faster than a hand
				if (timer == 1) mc.gameMode.startDestroyBlock(lectern, Direction.UP);
				else mc.gameMode.continueDestroyBlock(lectern, Direction.UP);
				if (timer > 200) fail("Can't break the lectern.");
			}
			case PLACE -> {
				int slot = hotbarSlot();
				if (slot < 0) { if (timer > 60) fail("Put a lectern in your hotbar."); return; } // the broken one may still be flying to you
				mc.player.getInventory().setSelectedSlot(slot);
				BlockPos below = lectern.below();
				mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(below).add(0, 0.5, 0), Direction.UP, below, false));
				if (mc.level.getBlockState(lectern).is(Blocks.LECTERN)) { step = Step.SETTLE; timer = 0; }
				else if (timer > 40) fail("Can't place the lectern back.");
			}
			case SETTLE -> { if (timer > 30) { step = Step.OPEN; timer = 0; } } // the villager needs a moment to take the job
			case OPEN -> {
				Entity v = villager();
				if (v == null) { fail("No villager next to the lectern."); return; }
				if (timer == 1) mc.gameMode.interact(mc.player, v, new EntityHitResult(v), InteractionHand.MAIN_HAND);
				if (mc.gui.screen() instanceof MerchantScreen ms && !ms.getMenu().getOffers().isEmpty()) { step = Step.CHECK; timer = 0; }
				else if (timer > 40) { timer = 0; if (++tries > 3) fail("The villager won't trade (already locked?)."); }
			}
			case CHECK -> {
				tries = 0; rolls++;
				if (mc.gui.screen() instanceof MerchantScreen ms) for (MerchantOffer o : ms.getMenu().getOffers()) {
					String hit = match(o);
					if (hit != null) {
						say("§aFound " + hit + " for " + o.getCostA().getCount() + " emeralds after " + rolls + " rolls!");
						mc.player.playSound(SoundEvents.PLAYER_LEVELUP, 1, 1);
						setEnabled(false);
						return;
					}
				}
				mc.player.closeContainer();
				step = Step.BREAK; timer = 0;
			}
		}
	}

	/** The book's enchant name and level if this offer is what we want. */
	private String match(MerchantOffer o) {
		ItemStack r = o.getResult();
		int cost = o.getCostA().getCount();
		if (!r.is(Items.ENCHANTED_BOOK) || cost > price.value || cost < minPrice.value) return null;
		ItemEnchantments e = r.get(DataComponents.STORED_ENCHANTMENTS);
		if (e == null) return null;
		for (var en : e.entrySet()) {
			var holder = en.getKey();
			String id = holder.getRegisteredName(); // e.g. minecraft:mending
			String name = id.substring(id.indexOf(':') + 1).replace('_', ' ');
			boolean nameOk = want.is("Any") || name.equalsIgnoreCase(want.get());
			boolean levelOk = maxLevel.value ? en.getIntValue() >= holder.value().getMaxLevel() : en.getIntValue() >= minLevel.value;
			if (nameOk && levelOk) return name + " " + en.getIntValue();
		}
		return null;
	}

	/** Best axe in the hotbar (netherite > diamond > iron ...), or -1. */
	private int axeSlot() {
		String[] tiers = {"wooden", "stone", "golden", "copper", "iron", "diamond", "netherite"};
		int best = -1, rank = -1;
		for (int i = 0; i < 9; i++) {
			String id = BuiltInRegistries.ITEM.getKey(mc.player.getInventory().getItem(i).getItem()).getPath();
			if (!id.endsWith("_axe")) continue;
			int r = 0;
			for (int t = 0; t < tiers.length; t++) if (id.startsWith(tiers[t] + "_")) r = t;
			if (r > rank) { rank = r; best = i; }
		}
		return best;
	}

	private int hotbarSlot() {
		for (int i = 0; i < 9; i++) if (mc.player.getInventory().getItem(i).is(Items.LECTERN)) return i;
		return -1;
	}

	private Entity villager() {
		Entity best = null;
		double bd = 36;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals("villager")) continue;
			double d = e.distanceToSqr(Vec3.atCenterOf(lectern));
			if (d < bd && mc.player.distanceToSqr(e) < 20) { bd = d; best = e; }
		}
		return best;
	}

	private void fail(String why) { say("§c" + why); setEnabled(false); }

	private void say(String s) { if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§d[Hoshi] §f" + s)); }
}
