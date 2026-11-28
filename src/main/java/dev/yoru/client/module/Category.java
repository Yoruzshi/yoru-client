package dev.yoru.client.module;

public enum Category {
	VISUALS("Visuals"), WORLD("World"), SKY("Sky"), COSMETICS("Cosmetics"), HUD("HUD"), COMBAT("Combat"), CLIENT("Client");

	public final String title;

	Category(String title) { this.title = title; }
}
