package client.ui.clickgui;

import client.core.ModuleManager;
import client.integration.MinecraftHudCanvas;
import client.module.ClientModule;
import client.module.HudCanvas;
import client.module.Setting;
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

/** Native Eaglercraft ClickGUI. All drawing is submitted through GuiGraphicsExtractor. */
public final class ClickGuiScreen extends Screen {
    private static final int PANEL = 0xE6101722;
    private static final int PANEL_SOFT = 0xC91C2938;
    private static final int BORDER = 0x665B7895;
    private static final int TEXT = 0xFFF2F7FF;
    private static final int MUTED = 0xFF9BAFC4;
    private static final int ACCENT = 0xFF76D7F2;

    private final ModuleManager modules;
    private ClientModule.Category category = ClientModule.Category.COMBAT_HUD;
    private final Map<String, AnimationUtil.Track> rowTracks = new HashMap<String, AnimationUtil.Track>();
    private final AnimationUtil.Track entrance = new AnimationUtil.Track(0.0f);
    private String search = "";
    private boolean listeningForKey;
    private ClientModule listeningModule;
    private float scroll;
    private float clock;

    public ClickGuiScreen(ModuleManager modules) {
        super(Component.literal("Nexus Client"));
        this.modules = modules;
    }

    @Override
    protected void init() {
        entrance.animateTo(1.0f, 0.34f);
        for (ClientModule module : modules.getModules()) {
            if (!rowTracks.containsKey(module.getName())) rowTracks.put(module.getName(), new AnimationUtil.Track(1.0f));
        }
    }

    @Override
    public void tick() {
        clock += 0.05f;
        entrance.update(0.05f, AnimationUtil.Curve.BACK_OUT);
        for (AnimationUtil.Track track : rowTracks.values()) track.update(0.05f, AnimationUtil.Curve.OUT_EXPO);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        HudCanvas canvas = new MinecraftHudCanvas(graphics, this.font);
        float open = entrance.getValue();
        int panelWidth = Math.min(760, this.width - 28);
        int panelHeight = Math.min(510, this.height - 28);
        float left = (this.width - panelWidth) * 0.5f;
        float top = (this.height - panelHeight) * 0.5f;
        float panelScale = 0.94f + 0.06f * open;
        graphics.pose().pushMatrix();
        graphics.pose().translate(this.width * 0.5f, this.height * 0.5f);
        graphics.pose().scale(panelScale, panelScale);
        graphics.pose().translate(-this.width * 0.5f, -this.height * 0.5f);

        canvas.roundedRect(left, top, panelWidth, panelHeight, 14, 0x66000000);
        canvas.roundedRect(left + 1, top + 1, panelWidth - 2, panelHeight - 2, 13, PANEL);
        canvas.roundedRect(left + 1, top + 1, panelWidth - 2, 58, 12, 0xE91B2B3C);
        canvas.line(left + 18, top + 58, left + panelWidth - 18, top + 58, 1, BORDER);
        canvas.text("NEXUS CLIENT", left + 22, top + 25, TEXT, 1.0f);
        canvas.text("FROST GLASS  /  " + category.name().replace('_', ' '), left + 22, top + 43, MUTED, 1.0f);

        float searchX = left + panelWidth - 250;
        canvas.roundedRect(searchX, top + 15, 164, 28, 8, 0xFF0B121B);
        canvas.text(search.isEmpty() ? "Search modules..." : search, searchX + 10, top + 34, search.isEmpty() ? MUTED : TEXT, 1.0f);
        canvas.roundedRect(left + panelWidth - 76, top + 15, 60, 28, 8, 0xFF23384A);
        canvas.text("HUD", left + panelWidth - 58, top + 34, TEXT, 1.0f);

        float navX = left + 14;
        float navY = top + 74;
        float navW = 142;
        float navH = panelHeight - 90;
        canvas.roundedRect(navX, navY, navW, navH, 10, 0x99101924);
        ClientModule.Category[] categories = ClientModule.Category.values();
        for (int i = 0; i < categories.length; i++) {
            float cy = navY + 10 + i * 43;
            boolean selected = categories[i] == category;
            canvas.roundedRect(navX + 8, cy, navW - 16, 34, 7, selected ? 0xFF29475B : 0x00101924);
            canvas.text(categories[i].name().replace('_', ' '), navX + 17, cy + 22, selected ? ACCENT : MUTED, 1.0f);
        }

        float listX = left + 170;
        float listY = navY;
        float listW = panelWidth - 184;
        float listH = navH;
        canvas.roundedRect(listX, listY, listW, listH, 10, 0x77101924);
        canvas.pushClip(listX + 2, listY + 2, listW - 4, listH - 4);
        List<ClientModule> entries = modules.getByCategory(category);
        float rowY = listY + 10 - scroll;
        String needle = search.toLowerCase();
        for (int i = 0; i < entries.size(); i++) {
            ClientModule module = entries.get(i);
            boolean matches = needle.isEmpty() || module.getName().toLowerCase().contains(needle)
                    || module.getDescription().toLowerCase().contains(needle);
            AnimationUtil.Track track = rowTracks.get(module.getName());
            if (track == null) {
                track = new AnimationUtil.Track(matches ? 1.0f : 0.0f);
                rowTracks.put(module.getName(), track);
            }
            if (matches && track.getValue() < 0.999f && !track.isRunning()) track.animateTo(1.0f, 0.18f);
            if (!matches && track.getValue() > 0.001f && !track.isRunning()) track.animateTo(0.0f, 0.18f);
            float visibility = track.getValue();
            if (visibility < 0.015f) continue;
            float rowHeight = 54.0f;
            float y = rowY + (1.0f - visibility) * 10.0f;
            int alpha = Math.max(0, Math.min(255, Math.round(visibility * 255.0f)));
            int card = (alpha << 24) | 0x001D2A38;
            canvas.roundedRect(listX + 10, y, listW - 20, rowHeight - 5, 8, card);
            canvas.text(module.getName(), listX + 22, y + 19, TEXT, 1.0f);
            canvas.text(module.getDescription(), listX + 22, y + 36, MUTED, 0.82f);
            float switchX = listX + listW - 58;
            canvas.roundedRect(switchX, y + 13, 34, 18, 9, module.isEnabled() ? 0xFF4A9BB4 : 0xFF3B4652);
            float knobX = module.isEnabled() ? switchX + 20 : switchX + 3;
            canvas.roundedRect(knobX, y + 16, 12, 12, 6, 0xFFF4FAFF);
            canvas.roundedRect(switchX - 56, y + 12, 48, 20, 6, 0xFF263747);
            canvas.text(listeningModule == module ? "PRESS" : keyName(module.getKeybind()), switchX - 51, y + 26,
                    listeningModule == module ? ACCENT : MUTED, 0.82f);
            rowY += rowHeight * visibility;
            if (rowY > listY + listH + 30) break;
        }
        canvas.popClip();

        canvas.text(listeningForKey ? "Press a key to bind  •  ESC cancels" : "Right Shift: open/close   •   Click a module to toggle",
                left + 20, top + panelHeight - 15, MUTED, 0.85f);
        graphics.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        float x = (float)event.x(), y = (float)event.y();
        float pw = Math.min(760, this.width - 28), ph = Math.min(510, this.height - 28);
        float left = (this.width - pw) * 0.5f, top = (this.height - ph) * 0.5f;
        if (inside(x,y,left+pw-76,top+15,60,28)) {
            this.minecraft.gui.setScreen(new HudEditorScreen(this.minecraft.clientBootstrap));
            return true;
        }
        float navX=left+14, navY=top+74;
        ClientModule.Category[] cats=ClientModule.Category.values();
        for(int i=0;i<cats.length;i++) {
            float cy=navY+10+i*43;
            if(inside(x,y,navX+8,cy,navX+126-(navX+8),34)) { category=cats[i]; scroll=0; return true; }
        }
        float searchX=left+pw-250;
        if(inside(x,y,searchX,top+15,164,28)) { search += ""; return true; }
        float listX=left+170, listY=navY, listW=pw-184;
        float rowY=listY+10-scroll;
        for(ClientModule module:modules.getByCategory(category)) {
            boolean match=search.isEmpty()||module.getName().toLowerCase().contains(search.toLowerCase())
                    ||module.getDescription().toLowerCase().contains(search.toLowerCase());
            AnimationUtil.Track track=rowTracks.get(module.getName());
            float visibility=track==null?(match?1:0):track.getValue();
            if(visibility<0.015f) continue;
            float h=54*visibility;
            float y0=rowY+(1-visibility)*10;
            if(inside(x,y,listX+10,y0,listW-20,49)) {
                float sx=listX+listW-58;
                if(x>=sx-60 && x<sx-8) { listeningModule=module; listeningForKey=true; }
                else module.toggle();
                return true;
            }
            rowY += 54*visibility;
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scroll = Math.max(0.0f, Math.min(1200.0f, scroll - (float)scrollY * 28.0f));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (listeningForKey) return true;
        int cp=event.codepoint();
        if (cp>=32 && cp<127 && search.length()<32) search += (char)cp;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (listeningForKey && listeningModule!=null) {
            if (event.key()==256) { listeningForKey=false; listeningModule=null; return true; }
            if (event.key()!=0) { listeningModule.setKeybind(event.key()); listeningForKey=false; listeningModule=null; return true; }
        }
        if (event.key()==259 && !search.isEmpty()) { search=search.substring(0,search.length()-1); return true; }
        if (event.key()==344 || event.key()==256) { onClose(); return true; }
        return true;
    }

    @Override
    public void onClose() {
        this.minecraft.clientBootstrap.getConfig().save();
        super.onClose();
    }

    private static boolean inside(float x,float y,float rx,float ry,float w,float h) {
        return x>=rx && y>=ry && x<rx+w && y<ry+h;
    }
    private static String keyName(int key) {
        if(key==0) return "NONE";
        if(key==344) return "RSHIFT";
        if(key>=65 && key<=90) return Character.toString((char)key);
        return "KEY "+key;
    }
}
