package pl.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.text.Text;

public class Panel extends Screen {
    public Panel() {
        super(Text.literal("Tolek Visuals"));
    }

    @Override
    protected void init() {
        int i = 0;
        for (String key : Config.OPTIONS) {
            addDrawableChild(ButtonWidget.builder(label(key), btn -> {
                Config.toggle(key);
                btn.setMessage(label(key));
            }).dimensions(column(i), row(i), 140, 20).build());
            i++;
        }
        addDrawableChild(ButtonWidget.builder(colorLabel(), btn -> {
            Config.nextColor();
            btn.setMessage(colorLabel());
        }).dimensions(column(i), row(i), 140, 20).build());
        i++;
        addDrawableChild(ButtonWidget.builder(Text.literal("BOOST FPS"), btn -> {
            boost();
            btn.setMessage(Text.literal("BOOST WLACZONY"));
        }).dimensions(column(i), row(i), 140, 20).build());
        i++;
        // podglad rozpadu bez zabijania
        addDrawableChild(ButtonWidget.builder(Text.literal("TEST ROZPADU"), btn -> {
            var pos = client.player.getPos().add(client.player.getRotationVec(1).multiply(1, 0, 1).normalize().multiply(3));
            Fx.burst(pos.x, client.player.getY(), pos.z);
            client.setScreen(null);
        }).dimensions(column(i), row(i), 140, 20).build());
    }

    private int column(int i) {
        return width / 2 + (i % 2 == 0 ? -142 : 2);
    }

    private int row(int i) {
        return 30 + i / 2 * 22;
    }

    // jednorazowo obniza ustawienia grafiki; mozna je przywrocic w opcjach gry
    private void boost() {
        var o = client.options;
        o.getCloudRenderMode().setValue(CloudRenderMode.OFF);
        o.getEntityShadows().setValue(false);
        o.getBiomeBlendRadius().setValue(0);
        o.getViewDistance().setValue(Math.min(o.getViewDistance().getValue(), 8));
        o.getSimulationDistance().setValue(5);
        o.getEnableVsync().setValue(false);
        o.getMaxFps().setValue(260);
        o.write();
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
