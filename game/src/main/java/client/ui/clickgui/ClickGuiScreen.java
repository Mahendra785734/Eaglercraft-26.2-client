package client.ui.clickgui;

import client.core.ModuleManager;
import client.integration.MinecraftHudCanvas;
import client.module.ClientModule;
import client.module.HudCanvas;
import client.ui.animation.AnimationUtil;
import client.ui.hud.HudEditorScreen;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Animated compact category-column ClickGUI. */
public final class ClickGuiScreen extends Screen {
    private static final int PANEL = 0xF00D0D13;
    private static final int COLUMN = 0xE8171721;
    private static final int TEXT = 0xFFF4F1FA;
    private static final int MUTED = 0xFFB6ADBF;
    private static final int PURPLE = 0xFF7136B5;
    private static final int PINK = 0xFFB34BCB;
    private static final int CYAN = 0xFF45B8C8;

    private final ModuleManager modules;
    private final AnimationUtil.Track opening = new AnimationUtil.Track(0.0f);
    private final Map<String, AnimationUtil.Track> toggles = new HashMap<String, AnimationUtil.Track>();
    private String search = "";
    private boolean searchFocused;
    private ClientModule listeningModule;
    private boolean listeningForKey;
    private float scroll;
    private float clock;

    public ClickGuiScreen(ModuleManager modules) {
        super(Component.literal("Nexus Client"));
        this.modules = modules;
    }

    @Override
    protected void init() {
        opening.animateTo(1.0f, 0.30f);
        for (ClientModule module : modules.getModules()) {
            if (!toggles.containsKey(module.getName())) {
                toggles.put(module.getName(), new AnimationUtil.Track(module.isEnabled() ? 1.0f : 0.0f));
            }
        }
    }

    @Override
    public void tick() {
        float dt = 0.05f;
        clock += dt;
        opening.update(dt, AnimationUtil.Curve.BACK_OUT);
        for (ClientModule module : modules.getModules()) {
            AnimationUtil.Track track = toggles.get(module.getName());
            if (track == null) {
                track = new AnimationUtil.Track(module.isEnabled() ? 1.0f : 0.0f);
                toggles.put(module.getName(), track);
            }
            float target = module.isEnabled() ? 1.0f : 0.0f;
            if (!track.isRunning() && Math.abs(track.getValue() - target) > 0.001f) {
                track.animateTo(target, 0.20f);
            }
            track.update(dt, AnimationUtil.Curve.OUT_EXPO);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        HudCanvas canvas = new MinecraftHudCanvas(graphics, this.font);
        ClientModule.Category[] categories = ClientModule.Category.values();
        float open = opening.getValue();
        float panelW = Math.min(this.width - 18.0f, 980.0f);
        float panelH = Math.min(this.height - 18.0f, 520.0f);
        float left = (this.width - panelW) * 0.5f;
        float top = (this.height - panelH) * 0.5f;
        float headerH = 25.0f;
        float gap = 4.0f;
        float colW = (panelW - gap * (categories.length - 1)) / categories.length;
        float listTop = top + headerH + 4.0f;
        float listH = panelH - headerH - 8.0f;

        graphics.pose().pushMatrix();
        graphics.pose().translate(this.width * 0.5f, this.height * 0.5f);
        graphics.pose().scale(0.94f + 0.06f * open, 0.94f + 0.06f * open);
        graphics.pose().translate(-this.width * 0.5f, -this.height * 0.5f);

        int glow = AnimationUtil.pulseColor(PURPLE, PINK, clock, 0.32f);
        canvas.roundedRect(left - 3, top - 3, panelW + 6, panelH + 6, 7, 0x99000000);
        canvas.roundedRect(left, top, panelW, panelH, 6, PANEL);
        canvas.roundedRect(left, top, panelW, 2, 2, glow);
        canvas.text("NEXUS", left + 8, top + 16, TEXT, 0.82f);
        canvas.text("CLIENT", left + 52, top + 16, MUTED, 0.64f);

        float searchW = Math.min(142.0f, panelW * 0.24f);
        float searchX = left + panelW - searchW - 7.0f;
        canvas.roundedRect(searchX, top + 5, searchW, 16, 4,
                searchFocused ? 0xFF382343 : 0xFF22212B);
        canvas.roundedRect(searchX, top + 5, 2, 16, 1, searchFocused ? PINK : PURPLE);
        canvas.text(search.isEmpty() ? "Search modules..." : search, searchX + 7, top + 16,
                search.isEmpty() ? MUTED : TEXT, 0.68f);

        canvas.pushClip(left, listTop, panelW, listH);
        String needle = search.toLowerCase();
        for (int c = 0; c < categories.length; c++) {
            float stagger = AnimationUtil.outExpo(AnimationUtil.clamp01((open - c * 0.045f) / 0.75f));
            float slide = (1.0f - stagger) * 12.0f;
            float x = left + c * (colW + gap);
            float drawX = x + slide;
            canvas.roundedRect(drawX, listTop, colW, listH, 4, COLUMN);
            canvas.roundedRect(drawX, listTop, colW, 15, 4,
                    AnimationUtil.pulseColor(PURPLE, PINK, clock + c * 0.16f, 0.20f));
            String categoryName = categories[c].name().replace('_', ' ');
            canvas.text(fit(categoryName, Math.max(5, (int)(colW / 4.2f))),
                    drawX + 4, listTop + 10, TEXT, 0.68f);

            List<ClientModule> entries = modules.getByCategory(categories[c]);
            float rowY = listTop + 18.0f - scroll;
            int rowIndex = 0;
            for (ClientModule module : entries) {
                boolean match = needle.isEmpty() || module.getName().toLowerCase().contains(needle)
                        || module.getDescription().toLowerCase().contains(needle);
                if (!match) continue;
                float rowH = 14.0f;
                boolean visible = rowY + rowH >= listTop && rowY <= listTop + listH;
                if (visible) {
                    boolean hovered = mouseX >= drawX + 1 && mouseX < drawX + colW - 1
                            && mouseY >= rowY && mouseY < rowY + rowH;
                    AnimationUtil.Track toggle = toggles.get(module.getName());
                    float enabled = toggle == null ? (module.isEnabled() ? 1.0f : 0.0f) : toggle.getValue();
                    if (hovered) {
                        canvas.roundedRect(drawX + 1, rowY, colW - 2, rowH - 0.5f, 2, 0x665C456B);
                    } else if (enabled > 0.02f) {
                        canvas.roundedRect(drawX + 1, rowY, colW - 2, rowH - 0.5f, 2,
                                (Math.round(enabled * 175) << 24) | 0x005B287C);
                        canvas.roundedRect(drawX + 1, rowY + 2, 1.5f, rowH - 4, 1, CYAN);
                    } else {
                        canvas.roundedRect(drawX + 1, rowY, colW - 2, rowH - 0.5f, 2, 0x332B2933);
                    }
                    canvas.text(fit(module.getName(), Math.max(5, (int)((colW - 17) / 4.1f))),
                            drawX + 5, rowY + 9.5f, enabled > 0.5f ? TEXT : (hovered ? TEXT : MUTED), 0.64f);
                    canvas.text(listeningModule == module ? "*" : "›", drawX + colW - 8, rowY + 9.5f,
                            listeningModule == module ? PINK : (enabled > 0.5f ? CYAN : MUTED), 0.70f);
                }
                rowY += rowH;
                rowIndex++;
            }
        }
        canvas.popClip();

        if (listeningForKey) {
            float pulse = 0.5f + 0.5f * (float)Math.sin(clock * 5.0f);
            canvas.roundedRect(left + panelW * 0.5f - 96, top + panelH - 21, 192, 16, 4,
                    AnimationUtil.pulseColor(0xEE30213A, 0xEE493052, pulse, 1.0f));
            canvas.text("PRESS A KEY  /  ESC TO CANCEL", left + panelW * 0.5f - 84,
                    top + panelH - 10, TEXT, 0.66f);
        } else {
            canvas.text("RIGHT SHIFT  •  CLOSE", left + 8, top + panelH - 7, MUTED, 0.58f);
        }
        graphics.pose().popMatrix();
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
        float headerH = 25.0f;
        float gap = 4.0f;
        float colW = (panelW - gap * (categories.length - 1)) / categories.length;
        float listTop = top + headerH + 4.0f;
        float listH = panelH - headerH - 8.0f;
        float searchW = Math.min(142.0f, panelW * 0.24f);
        float searchX = left + panelW - searchW - 7.0f;

        if (inside(x, y, searchX, top + 5, searchW, 16)) {
            searchFocused = true;
            return true;
        }
        searchFocused = false;

        if (inside(x, y, left, listTop, panelW, listH)) {
            String needle = search.toLowerCase();
            for (int c = 0; c < categories.length; c++) {
                float colX = left + c * (colW + gap);
                if (!inside(x, y, colX, listTop, colW, listH)) continue;
                float rowY = listTop + 18.0f - scroll;
                for (ClientModule module : modules.getByCategory(categories[c])) {
                    boolean match = needle.isEmpty() || module.getName().toLowerCase().contains(needle)
                            || module.getDescription().toLowerCase().contains(needle);
                    if (!match) continue;
                    if (inside(x, y, colX + 1, rowY, colW - 2, 14.0f)) {
                        if (x >= colX + colW - 15) {
                            listeningModule = module;
                            listeningForKey = true;
                        } else {
                            module.toggle();
                            AnimationUtil.Track track = toggles.get(module.getName());
                            if (track != null) track.animateTo(module.isEnabled() ? 1.0f : 0.0f, 0.22f);
                            this.minecraft.clientBootstrap.getConfig().save();
                        }
                        return true;
                    }
                    rowY += 14.0f;
                }
            }
        }

        if (inside(x, y, left, top, 48, 23)) {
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
