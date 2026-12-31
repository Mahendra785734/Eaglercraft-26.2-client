package client.movement;

import client.module.ClientModule;
import client.module.Setting;

/**
 * Singleplayer-only Scaffold configuration shell.
 *
 * The current module API has no block-world, inventory, rotation, or placement
 * hooks. This class therefore exposes settings only and never places blocks.
 */
public final class Scaffold extends ClientModule {
    private final Setting.ModeValue mode =
            new Setting.ModeValue("Mode", "Normal", new String[] {"Normal", "GodBridge", "TellyBridge"});
    private final Setting.NumberValue delay =
            new Setting.NumberValue("Place Delay (ms)", 100.0f, 0.0f, 500.0f);
    private final Setting.BooleanValue preview =
            new Setting.BooleanValue("Preview", true);
    private final Setting.BooleanValue keepY =
            new Setting.BooleanValue("Keep Y", false);
    private boolean singleplayerContext;

    public Scaffold() {
        super("Scaffold", "Singleplayer bridge settings; placement adapter not connected.",
                Category.MOVEMENT, 0);
        addSetting(mode);
        addSetting(delay);
        addSetting(preview);
        addSetting(keepY);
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
        // Intentionally no movement, rotation, inventory, or placement actions.
    }
}
