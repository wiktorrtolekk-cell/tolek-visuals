package pl.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class Panel extends Screen {
    public Panel() {
        super(Text.literal("Tolek Visuals"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 100;
        int y = 30;
        for (String key : Config.OPTIONS) {
            addDrawableChild(ButtonWidget.builder(label(key), b -> {
                Config.toggle(key);
                b.setMessage(label(key));
            }).dimensions(x, y, 200, 20).build());
            y += 22;
        }
        addDrawableChild(ButtonWidget.builder(colorLabel(), b -> {
            Config.nextColor();
            b.setMessage(colorLabel());
        }).dimensions(x, y, 200, 20).build());
    }

    private Text label(String key) {
        return Text.literal(key + ": " + (Config.on(key) ? "WL" : "WYL"));
    }

    private Text colorLabel() {
        return Text.literal("kolor aury: " + Config.COLORS[Config.color()]);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFF55FFFF);
    }

    @Override
    public void close() {
        client.setScreen(new Editor());
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
