package dev.yoru.client.mixin;

import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Drops the cached GUI item icons so in-place sprite swaps show in the hotbar and inventory too. */
@Mixin(GuiRenderer.class)
public interface GuiRendererAccessor {
	@Invoker("invalidateItemAtlas")
	void yoru$invalidateItemAtlas();
}
