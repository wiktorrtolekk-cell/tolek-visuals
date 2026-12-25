package pl.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class Editor extends Screen {
    private Hud.Element dragged;
    private int offX, offY;

    public Editor() {
        super(Text.literal("Tolek Visuals"));
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("USTAWIENIA TOLEK VISUALS"),
                b -> client.setScreen(new Panel())).dimensions(width / 2 - 90, height / 2 - 10, 180, 20).build());
        // przyciski przywracajace ukryte okienka
        int y = height - 22;
        for (Hud.Element e : Hud.Element.values()) {
            if (e.visible()) continue;
            addDrawableChild(ButtonWidget.builder(Text.literal("+ " + e.title), b -> {
                Config.toggle(e.name() + ".widoczny");
                clearAndInit();
            }).dimensions(4, y, 110, 18).build());
            y -= 20;
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x60000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        Hud.draw(ctx, true);
        for (Hud.Element e : Hud.Element.values()) {
            if (!e.visible()) continue;
            int x = e.x(width), y = e.y(height);
            ctx.drawBorder(x - 2, y - 2, e.w + 4, e.h + 4, 0x80FFFFFF);
            ctx.drawTextWithShadow(textRenderer, e.title, x, y + e.h + 4, 0xFFCCCCCC);
            ctx.fill(x + e.w - 4, y - 6, x + e.w + 6, y + 4, 0xFFE04040);
            ctx.fill(x + e.w - 2, y - 2, x + e.w + 4, y, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (Hud.Element e : Hud.Element.values()) {
                if (!e.visible()) continue;
                int x = e.x(width), y = e.y(height);
                if (mx >= x + e.w - 4 && mx <= x + e.w + 6 && my >= y - 6 && my <= y + 4) {
                    Config.toggle(e.name() + ".widoczny");
                    clearAndInit();
                    return true;
                }
                if (mx >= x && mx <= x + e.w && my >= y && my <= y + e.h) {
                    dragged = e;
                    offX = (int) mx - x;
                    offY = (int) my - y;
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragged != null) {
            Config.set(dragged.name() + ".x", (int) mx - offX);
            Config.set(dragged.name() + ".y", (int) my - offY);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragged != null) {
            Config.save();
            dragged = null;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
