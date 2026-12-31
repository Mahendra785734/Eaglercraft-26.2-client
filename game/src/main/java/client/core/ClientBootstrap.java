package client.core;

import client.module.ClientModule;
import client.module.HudCanvas;
import client.module.impl.UtilityModules;
import client.module.impl.RequestedModuleCatalog;
import client.ui.hud.HudLayout;

/** Explicit bootstrap. Call once from the client initialization hook. */
public final class ClientBootstrap {
    private final ModuleManager modules = new ModuleManager();
    private final HudLayout hudLayout = new HudLayout();
    private final ClientConfigManager config;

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
        hudLayout.add(new HudLayout.Element("ArrayList", 1040, 38, 190, 42));
        hudLayout.add(new HudLayout.Element("Watermark", 12, 12, 150, 34));
        hudLayout.add(new HudLayout.Element("Notifications", 1000, 190, 230, 52));
        hudLayout.add(new HudLayout.Element("TargetHUD", 850, 300, 180, 72));
        hudLayout.add(new HudLayout.Element("Keystrokes", 12, 590, 116, 72));
        config = new ClientConfigManager(modules, hudLayout, new EaglerConfigStorage(), EaglerConfigStorage.defaultConfigPath());
        config.load();
    }

    public ModuleManager getModules() { return modules; }
    public HudLayout getHudLayout() { return hudLayout; }
    public ClientConfigManager getConfig() { return config; }

    public void renderHud(HudCanvas canvas, float deltaTime) {
        modules.renderHud(canvas, deltaTime);
        hudLayout.render(canvas, modules);
    }

    public void onWorldUnload() {
        // Prevent stale module state from leaking between worlds.
        for (ClientModule module : modules.getModules()) module.setEnabled(false);
    }
}
