package client.ui.clickgui;

import client.core.ModuleManager;
import client.integration.MinecraftHudCanvas;
import client.module.ClientModule;
import client.module.HudCanvas;
import client.ui.hud.HudEditorScreen;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Compact multi-column ClickGUI inspired by the classic category-array layout. */
public final class ClickGuiScreen extends Screen {
    private static final int PANEL = 0xE80A0A0D;
    private static final int COLUMN = 0xE8121218;
    private static final int TEXT = 0xFFF2F2F5;
    private static final int MUTED = 0xFFB9B9C2;
    private static final int PURPLE = 0xFF7626B8;
    private static final int PURPLE_ON = 0xFF9A42D5;

    private final ModuleManager modules;
    private String search = "";
    private boolean searchFocused;
    private ClientModule listeningModule;
    private boolean listeningForKey;
    private float scroll;

    public ClickGuiScreen(ModuleManager modules) {
        super(Component.literal("Nexus Client"));
        this.modules = modules;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        HudCanvas canvas = new MinecraftHudCanvas(graphics, this.font);
        ClientModule.Category[] categories = ClientModule.Category.values();

        float panelW = Math.min(this.width - 18.0f, 980.0f);
        float panelH = Math.min(this.height - 18.0f, 520.0f);
        float left = (this.width - panelW) * 0.5f;
        float top = (this.height - panelH) * 0.5f;
        float headerH = 23.0f;
        float gap = 3.0f;
        float colW = (panelW - gap * (categories.length - 1)) / categories.length;
        float listTop = top + headerH + 3.0f;
        float listH = panelH - headerH - 6.0f;

        canvas.roundedRect(left - 2, top - 2, panelW + 4, panelH + 4, 5, 0x99000000);
        canvas.roundedRect(left, top, panelW, panelH, 4, PANEL);
        canvas.text("NEXUS", left + 7, top + 15, TEXT, 0.76f);

        float searchW = Math.min(132.0f, panelW * 0.23f);
        float searchX = left + panelW - searchW - 6.0f;
        canvas.roundedRect(searchX, top + 4, searchW, 15, 3, searchFocused ? 0xFF302039 : 0xFF202027);
        String searchText = search.isEmpty() ? "Search..." : search;
        canvas.text(searchText, searchX + 5, top + 15, search.isEmpty() ? MUTED : TEXT, 0.68f);

        canvas.pushClip(left, listTop, panelW, listH);
        String needle = search.toLowerCase();
        for (int c = 0; c < categories.length; c++) {
            float x = left + c * (colW + gap);
            canvas.roundedRect(x, listTop, colW, listH, 3, COLUMN);
            canvas.roundedRect(x, listTop, colW, 14, 3, PURPLE);
            String categoryName = categories[c].name().replace('_', ' ');
            canvas.text(fit(categoryName, Math.max(5, (int)(colW / 4.4f))), x + 4, listTop + 10, TEXT, 0.67f);

            List<ClientModule> entries = modules.getByCategory(categories[c]);
            float rowY = listTop + 16.0f - scroll;
            for (ClientModule module : entries) {
                boolean match = needle.isEmpty() || module.getName().toLowerCase().contains(needle)
                        || module.getDescription().toLowerCase().contains(needle);
                if (!match) continue;
                float rowH = 13.0f;
                if (rowY + rowH >= listTop && rowY <= listTop + listH) {
                    if (module.isEnabled()) {
                        canvas.roundedRect(x + 1, rowY, colW - 2, rowH - 0.5f, 1, 0xAA54217B);
                    } else {
                        canvas.roundedRect(x + 1, rowY, colW - 2, rowH - 0.5f, 1, 0x332A2A32);
                    }
                    canvas.text(fit(module.getName(), Math.max(5, (int)((colW - 15) / 4.2f))),
                            x + 4, rowY + 9, module.isEnabled() ? TEXT : MUTED, 0.62f);
                    canvas.text("⌄", x + colW - 9, rowY + 9, module.isEnabled() ? TEXT : MUTED, 0.62f);
                }
                rowY += rowH;
            }
        }
        canvas.popClip();

        if (listeningForKey) {
            canvas.roundedRect(left + panelW * 0.5f - 88, top + panelH - 20, 176, 15, 3, 0xEE24202B);
            canvas.text("Press a key  •  ESC cancels", left + panelW * 0.5f - 78, top + panelH - 10, TEXT, 0.68f);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        float x = (float)event.x();
        float y = (float)event.y();
        ClientModule.Category[] categories = ClientModule.Category.values();
        float panelW = Math.min(this.width - 18.0f, 980.0f);
        float panelH = Math.min(this.height - 18.0f, 520.0f);
        float left = (this.width - panelW) * 0.5f;
        float top = (this.height - panelH) * 0.5f;
        float headerH = 23.0f;
        float gap = 3.0f;
        float colW = (panelW - gap * (categories.length - 1)) / categories.length;
        float listTop = top + headerH + 3.0f;
        float listH = panelH - headerH - 6.0f;
        float searchW = Math.min(132.0f, panelW * 0.23f);
        float searchX = left + panelW - searchW - 6.0f;

        if (inside(x, y, searchX, top + 4, searchW, 15)) {
            searchFocused = true;
            return true;
        }
        searchFocused = false;

        if (inside(x, y, left, listTop, panelW, listH)) {
            String needle = search.toLowerCase();
            for (int c = 0; c < categories.length; c++) {
                float colX = left + c * (colW + gap);
                if (!inside(x, y, colX, listTop, colW, listH)) continue;
                float rowY = listTop + 16.0f - scroll;
                for (ClientModule module : modules.getByCategory(categories[c])) {
                    boolean match = needle.isEmpty() || module.getName().toLowerCase().contains(needle)
                            || module.getDescription().toLowerCase().contains(needle);
                    if (!match) continue;
                    if (inside(x, y, colX + 1, rowY, colW - 2, 13.0f)) {
                        if (x >= colX + colW - 15) {
                            listeningModule = module;
                            listeningForKey = true;
                        } else {
                            module.toggle();
                            this.minecraft.clientBootstrap.getConfig().save();
                        }
                        return true;
                    }
                    rowY += 13.0f;
                }
            }
        }

        // The compact layout keeps the HUD editor reachable from the top-left title area.
        if (inside(x, y, left, top, 48, 22)) {
            this.minecraft.gui.setScreen(new HudEditorScreen(this.minecraft.clientBootstrap));
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scroll = Math.max(0.0f, Math.min(2400.0f, scroll - (float)scrollY * 18.0f));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (listeningForKey) return true;
        if (searchFocused && event.codepoint() >= 32 && event.codepoint() < 127 && search.length() < 32) {
            search += (char)event.codepoint();
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (listeningForKey && listeningModule != null) {
            if (event.key() == 256) {
                listeningForKey = false;
                listeningModule = null;
                return true;
            }
            if (event.key() != 0) {
                listeningModule.setKeybind(event.key());
                listeningForKey = false;
                listeningModule = null;
                this.minecraft.clientBootstrap.getConfig().save();
                return true;
            }
        }
        if (searchFocused && event.key() == 259 && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        if (event.key() == 344 || event.key() == 256) {
            onClose();
            return true;
        }
        return true;
    }

    @Override
    public void onClose() {
        this.minecraft.clientBootstrap.getConfig().save();
        super.onClose();
    }

    private static String fit(String value, int maxChars) {
        if (value == null) return "";
        if (value.length() <= maxChars) return value;
        return maxChars <= 1 ? value.substring(0, 1) : value.substring(0, maxChars - 1) + "…";
    }

    private static boolean inside(float x, float y, float rx, float ry, float w, float h) {
        return x >= rx && y >= ry && x < rx + w && y < ry + h;
    }
}
