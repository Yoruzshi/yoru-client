package dev.yoru.client.module;

public enum Category {
	VISUALS("Visuals", "✦"), WORLD("World", "☘"), SKY("Sky", "☁"), COSMETICS("Cosmetics", "✿"), GARAGE("Garage", "◆"),
	HUD("HUD", "▣"), COMBAT("Combat", "⚔"), CLIENT("Client", "⚙"), PACKS("Packs", "🎨");

	public final String title, icon;

	Category(String title, String icon) { this.title = title; this.icon = icon; }
}
