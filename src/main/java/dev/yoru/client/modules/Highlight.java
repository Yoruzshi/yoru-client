package dev.yoru.client.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import dev.yoru.client.module.Setting;
import dev.yoru.client.render.Draw3D;
import dev.yoru.client.render.World3D;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

/** Glowing outline on entities, visible through walls. Singleplayer only. */
public class Highlight extends Module implements World3D.Renderer {
	public static Highlight INSTANCE;
	private final Setting.Bool players = add(new Setting.Bool("Players", true));
	private final Setting.Bool monsters = add(new Setting.Bool("Monsters", true));
	private final Setting.Bool animals = add(new Setting.Bool("Animals", false));
	private final Setting.Bool items = add(new Setting.Bool("Items", false));
	private final Setting.Bool endCrystals = add(new Setting.Bool("End Crystals", false));
	private final Setting.Color color = add(new Setting.Color("Color", 0.92f, false));
	private final Setting.Bool typeColors = add(new Setting.Bool("Color by type", true));
	private final Setting.Bool box = add(new Setting.Bool("Box outline", false));

	public Highlight() {
		super("Highlight", "Players, mobs and items glow with an outline you can see through walls. Singleplayer only.", Category.COMBAT, false);
		INSTANCE = this;
	}

	@Override
	public void render3D(PoseStack.Pose pose, VertexConsumer buf, float pt) {
		if (!box.value || mc.level == null) return;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!shouldGlow(e)) continue;
			var aabb = e.getBoundingBox();
			Draw3D.edges(pose, buf, aabb, 0.012, 0xFF000000 | color(e));
		}
	}

	@Override
	public boolean singleplayerOnly() { return true; }

	public boolean shouldGlow(Entity e) {
		if (!isEnabled() || e == mc.player) return false;
		if (e instanceof Player) return players.value;
		if (e instanceof ItemEntity) return items.value;
		if (e instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal) return endCrystals.value;
		MobCategory c = e.getType().getCategory();
		if (c == MobCategory.MONSTER) return monsters.value;
		if (c != MobCategory.MISC) return animals.value;
		return false;
	}

	public int color(Entity e) {
		if (typeColors.value) {
			if (e instanceof Player) return 0x55AAFF;
			if (e instanceof ItemEntity) return 0xFFD84A;
			if (e instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal) return 0xFF55FF;
			if (e.getType().getCategory() == MobCategory.MONSTER) return 0xFF4A5A;
			return 0x6CFF7A;
		}
		return color.rgb(255, 0) & 0xFFFFFF;
	}
}
