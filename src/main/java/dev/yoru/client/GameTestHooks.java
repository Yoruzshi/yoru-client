package dev.yoru.client;

/** Runtime flags used only by the automated client GameTest harness. */
public final class GameTestHooks {
    private GameTestHooks() {}
    public static volatile boolean allowVanillaTitleForGameTest;
}
