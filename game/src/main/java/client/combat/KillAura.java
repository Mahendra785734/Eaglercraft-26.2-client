package client.combat;

import client.module.ClientModule;
import client.module.Setting;

/**
 * Singleplayer-only KillAura configuration shell.
 *
 * The current module API does not expose a player/world/attack adapter, so this
 * class deliberately performs no targeting, rotation, or attack actions.
 */
public final class KillAura extends ClientModule {
    private final Setting.NumberValue range =
            new Setting.NumberValue("Range", 3.5f, 1.0f, 6.0f);
    private final Setting.ModeValue targetMode =
            new Setting.ModeValue("Target Mode", "Nearest", new String[] {"Nearest", "Single"});
    private final Setting.BooleanValue players =
            new Setting.BooleanValue("Players", true);
    private final Setting.BooleanValue mobs =
            new Setting.BooleanValue("Mobs", false);
    private boolean singleplayerContext;

    public KillAura() {
        super("KillAura", "Singleplayer practice settings; action adapter not connected.",
                Category.COMBAT_HUD, 0);
        addSetting(range);
        addSetting(targetMode);
        addSetting(players);
        addSetting(mobs);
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
        // Intentionally no combat actions until a safe local-player adapter exists.
    }
}
