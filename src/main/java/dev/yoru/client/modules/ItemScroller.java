package dev.yoru.client.modules;

import dev.yoru.client.module.Category;
import dev.yoru.client.module.Module;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

/** The real Item Scroller mod behavior: scroll your mouse wheel over a container slot to quick-move that stack to the other inventory. */
public class ItemScroller extends Module {
	public static ItemScroller INSTANCE;

	public ItemScroller() {
		super("Item Scroller", "Scroll over a slot in a chest/furnace/etc to quick-move that item to the other inventory.", Category.CLIENT, false);
		INSTANCE = this;
	}

	/** Called from the container-screen mixin on every scroll while a slot is hovered. Returns true if it handled the scroll. */
	public boolean handleScroll(AbstractContainerMenu menu, Slot hovered, double scrollY) {
		if (mc.player == null || hovered.getItem().isEmpty()) return false;
		mc.gameMode.handleContainerInput(menu.containerId, hovered.index, 0, ContainerInput.QUICK_MOVE, mc.player);
		return true;
	}
}
