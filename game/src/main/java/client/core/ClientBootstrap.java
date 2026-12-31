package client.core;

import client.module.ClientModule;
import client.module.impl.UtilityModules;
import client.module.impl.RequestedModuleCatalog;

/** Explicit bootstrap. Call once from the client initialization hook. */
public final class ClientBootstrap {
    private final ModuleManager modules = new ModuleManager();

    public ClientBootstrap() {
        modules.register(new UtilityModules.CoordinatesHUD());
        modules.register(new UtilityModules.CPSCounter());
        modules.register(new UtilityModules.Speedometer());
        modules.register(new UtilityModules.Zoom());
        modules.register(new UtilityModules.Fullbright());
        modules.register(new UtilityModules.Keystrokes());
        modules.register(new UtilityModules.CrosshairPlus());
        modules.register(new UtilityModules.Notifications());
        modules.register(new UtilityModules.ArrayListHUD());
        RequestedModuleCatalog.registerInto(modules);
    }

    public ModuleManager getModules() { return modules; }

    public void onWorldUnload() {
        // Prevent stale module state from leaking between worlds.
        for (ClientModule module : modules.getModules()) module.setEnabled(false);
    }
}
