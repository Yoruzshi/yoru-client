package dev.yoru.client.test;

import dev.yoru.client.gui.ClickGui;
import dev.yoru.client.gui.YoruTitleScreen;
import dev.yoru.client.module.ModuleManager;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Smoke test run in CI: boots the real client, checks our screens open, saves screenshots. */
public class YoruGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext ctx) {
		ctx.waitForScreen(YoruTitleScreen.class);
		ctx.waitTicks(40);
		ctx.takeScreenshot("01_title");

		ctx.setScreen(ClickGui::new);
		ctx.waitTicks(20);
		ctx.takeScreenshot("02_menu");
		ctx.setScreen(YoruTitleScreen::new);

		try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			ctx.runOnClient(mc -> ModuleManager.MODULES.forEach(m -> { if (m.name.equals("Keystrokes")) m.setEnabled(true); }));
			ctx.waitTicks(20);
			ctx.takeScreenshot("03_ingame_hud");
			ctx.setScreen(ClickGui::new);
			ctx.waitTicks(20);
			ctx.takeScreenshot("04_menu_ingame");
			ctx.setScreen(() -> null);
		}
	}
}
