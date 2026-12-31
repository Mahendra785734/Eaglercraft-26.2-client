package client.combat;

import client.module.ClientModule;
import client.module.Setting;

/**
 * Singleplayer-only TriggerBot configuration shell.
 *
 * The current module API does not expose crosshair-target or attack input
 * hooks, so this class intentionally does not perform attacks.
 */
public final class TriggerBot extends ClientModule {
    private final Setting.NumberValue delay =
            new Setting.NumberValue("Delay (ms)", 100.0f, 0.0f, 500.0f);
    private final Setting.BooleanValue requireCritical =
            new Setting.BooleanValue("Require Critical", false);
    private boolean singleplayerContext;

    public TriggerBot() {
        super("TriggerBot", "Singleplayer practice settings; attack hook not connected.",
                Category.COMBAT_HUD, 0);
        addSetting(delay);
        addSetting(requireCritical);
    }

    /** A future local-world adapter must set this from the active world. */
    public void setSingleplayerContext(boolean singleplayer) {
        singleplayerContext = singleplayer;
    }

    public boolean canRunInCurrentWorld() {
        return singleplayerContext;
    }

    @Override
    public void onTick(float deltaTime) {
        if (!canRunInCurrentWorld()) return;
        // Intentionally no attack actions until a safe local-player adapter exists.
    }
}
