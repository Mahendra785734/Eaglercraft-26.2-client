package client.ui.hud;

import client.ui.animation.AnimationUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Draggable HUD element positions with optional grid and magnetic edge snapping. */
public final class HudLayout {
    public static final class Element {
        public final String id;
        public float x, y, width, height;
        public Element(String id, float x, float y, float width, float height) {
            this.id=id; this.x=x; this.y=y; this.width=width; this.height=height;
        }
    }

    private final List<Element> elements = new ArrayList<Element>();
    private float gridSize = 4.0f;
    private float snapDistance = 8.0f;
    private boolean snapEnabled = true;
    private float guideX = -1.0f;
    private float guideY = -1.0f;

    public void add(Element element) {
        if (element == null || find(element.id) != null) throw new IllegalArgumentException("HUD element");
        elements.add(element);
    }

    public Element find(String id) {
        for (int i=0;i<elements.size();i++) if (elements.get(i).id.equals(id)) return elements.get(i);
        return null;
    }

    public List<Element> getElements() { return Collections.unmodifiableList(elements); }
    public void setGridSize(float size) { gridSize = Math.max(1.0f, size); }
    public void setSnapDistance(float distance) { snapDistance = Math.max(0.0f, distance); }
    public void setSnapEnabled(boolean enabled) { snapEnabled = enabled; }
    public float getGuideX() { return guideX; }
    public float getGuideY() { return guideY; }

    public void move(String id, float x, float y, int screenWidth, int screenHeight) {
        Element e = find(id);
        if (e == null) return;
        float nx = x, ny = y;
        guideX = guideY = -1.0f;
        if (snapEnabled) {
            float gridX = Math.round(nx / gridSize) * gridSize;
            float gridY = Math.round(ny / gridSize) * gridSize;
            if (Math.abs(gridX - nx) <= snapDistance) nx = gridX;
            if (Math.abs(gridY - ny) <= snapDistance) ny = gridY;
            if (Math.abs(nx) <= snapDistance) { nx = 0; guideX = 0; }
            if (Math.abs(ny) <= snapDistance) { ny = 0; guideY = 0; }
            float right = screenWidth - e.width;
            float bottom = screenHeight - e.height;
            if (Math.abs(nx - right) <= snapDistance) { nx = right; guideX = screenWidth; }
            if (Math.abs(ny - bottom) <= snapDistance) { ny = bottom; guideY = screenHeight; }
            // Center guides help align widgets without an expensive pairwise layout pass.
            float centerX = (screenWidth - e.width) * 0.5f;
            float centerY = (screenHeight - e.height) * 0.5f;
            if (Math.abs(nx - centerX) <= snapDistance) { nx = centerX; guideX = screenWidth * 0.5f; }
            if (Math.abs(ny - centerY) <= snapDistance) { ny = centerY; guideY = screenHeight * 0.5f; }
        }
        e.x = Math.max(0, Math.min(Math.max(0, screenWidth - e.width), nx));
        e.y = Math.max(0, Math.min(Math.max(0, screenHeight - e.height), ny));
    }

    public void update(float deltaTime) { AnimationUtil.clampDelta(deltaTime); }
}
