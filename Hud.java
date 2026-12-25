package pl.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.hit.EntityHitResult;

public class Hud {
    public enum Element {
        KLAWISZE("Klawisze", 6, 6, 64, 62),
        FPS("Licznik FPS", 6, 84, 60, 16),
        KOORDY("Koordynaty", 6, 112, 120, 16),
        TOTEMY("Licznik totemów", 6, 140, 90, 22),
        EFEKTY("Efekty mikstur", 200, 6, 130, 62),
        CEL("Karta celu", 200, 90, 130, 36);

        public final String title;
        public final int defX, defY, w, h;

        Element(String title, int x, int y, int w, int h) {
            this.title = title;
            this.defX = x;
            this.defY = y;
            this.w = w;
            this.h = h;
        }

        public int x(int screenW) {
            return Math.max(0, Math.min(Config.num(name() + ".x", defX), screenW - w));
        }

        public int y(int screenH) {
            return Math.max(0, Math.min(Config.num(name() + ".y", defY), screenH - h));
        }

        public boolean visible() {
            return Config.on(name() + ".widoczny");
        }
    }

    // preview = true w edytorze, zeby puste okienka tez bylo widac
    public static void draw(DrawContext ctx, boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        if (Config.on("zbroja")) armor(ctx, mc);
        for (Element e : Element.values()) {
            if (e.visible()) drawOne(ctx, mc, e, e.x(ctx.getScaledWindowWidth()), e.y(ctx.getScaledWindowHeight()), preview);
        }
    }

    // helm i napiersnik po lewej od paska, spodnie i buty po prawej
    private static void armor(DrawContext ctx, MinecraftClient mc) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int cx = ctx.getScaledWindowWidth() / 2;
        for (int i = 0; i < slots.length; i++) {
            ItemStack stack = mc.player.getEquippedStack(slots[i]);
            if (stack.isEmpty()) continue;
            boolean left = i < 2;
            int y = ctx.getScaledWindowHeight() - (i % 2 == 0 ? 36 : 18);
            int percent = stack.getMaxDamage() > 0
                    ? (stack.getMaxDamage() - stack.getDamage()) * 100 / stack.getMaxDamage() : 100;
            int color = percent > 50 ? 0xFF55FF55 : percent > 20 ? 0xFFFFFF55 : 0xFFFF5555;
            String label = percent + "%";
            int iconX = left ? cx - 172 : cx + 130;
            int textX = left ? iconX + 19 : iconX - 3 - mc.textRenderer.getWidth(label);
            ctx.drawItem(stack, iconX, y);
            text(ctx, mc, label, textX, y + 4, color);
        }
    }

    private static void box(DrawContext ctx, int x, int y, int w, int h) {
        ctx.fill(x, y, x + w, y + h, 0x90101015);
    }

    private static void text(DrawContext ctx, MinecraftClient mc, String s, int x, int y, int color) {
        ctx.drawTextWithShadow(mc.textRenderer, s, x, y, color);
    }

    private static void key(DrawContext ctx, MinecraftClient mc, String s, boolean down, int x, int y, int w) {
        ctx.fill(x, y, x + w, y + 20, down ? 0xC0FFFFFF : 0x90101015);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, s, x + w / 2, y + 6, down ? 0xFF000000 : 0xFFFFFFFF);
    }

    private static void drawOne(DrawContext ctx, MinecraftClient mc, Element e, int x, int y, boolean preview) {
        var p = mc.player;
        switch (e) {
            case KLAWISZE -> {
                var o = mc.options;
                key(ctx, mc, "W", o.forwardKey.isPressed(), x + 22, y, 20);
                key(ctx, mc, "A", o.leftKey.isPressed(), x, y + 21, 20);
                key(ctx, mc, "S", o.backKey.isPressed(), x + 22, y + 21, 20);
                key(ctx, mc, "D", o.rightKey.isPressed(), x + 44, y + 21, 20);
                key(ctx, mc, "LPM", o.attackKey.isPressed(), x, y + 42, 31);
                key(ctx, mc, "PPM", o.useKey.isPressed(), x + 33, y + 42, 31);
            }
            case FPS -> {
                box(ctx, x, y, e.w, e.h);
                text(ctx, mc, mc.getCurrentFps() + " FPS", x + 4, y + 4, 0xFF55FFFF);
            }
            case KOORDY -> {
                box(ctx, x, y, e.w, e.h);
                text(ctx, mc, String.format("XYZ: %.0f %.0f %.0f", p.getX(), p.getY(), p.getZ()), x + 4, y + 4, 0xFFFFFFFF);
            }
            case TOTEMY -> {
                box(ctx, x, y, e.w, e.h);
                ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), x + 3, y + 3);
                text(ctx, mc, "Przy sobie: " + p.getInventory().count(Items.TOTEM_OF_UNDYING), x + 22, y + 7, 0xFFFF5555);
            }
            case EFEKTY -> {
                if (p.getStatusEffects().isEmpty() && !preview) return;
                box(ctx, x, y, e.w, e.h);
                text(ctx, mc, "Efekty", x + 4, y + 4, 0xFF55FFFF);
                int line = y + 16;
                for (StatusEffectInstance s : p.getStatusEffects()) {
                    if (line > y + e.h - 10) break;
                    String time = s.isInfinite() ? "**:**"
                            : String.format("%d:%02d", s.getDuration() / 1200, s.getDuration() / 20 % 60);
                    String name = s.getEffectType().value().getName().getString() + " " + (s.getAmplifier() + 1);
                    text(ctx, mc, mc.textRenderer.trimToWidth(name, 90), x + 4, line, 0xFFFFFFFF);
                    text(ctx, mc, time, x + e.w - 30, line, 0xFFAAAAAA);
                    line += 11;
                }
            }
            case CEL -> {
                LivingEntity t = mc.crosshairTarget instanceof EntityHitResult hit
                        && hit.getEntity() instanceof LivingEntity l ? l : null;
                if (t == null && !preview) return;
                LivingEntity shown = t != null ? t : p;
                box(ctx, x, y, e.w, e.h);
                text(ctx, mc, shown.getName().getString(), x + 4, y + 4, 0xFFFFFFFF);
                text(ctx, mc, String.format("%.1f HP  %.1f m", shown.getHealth(), p.distanceTo(shown)), x + 4, y + 15, 0xFFAAAAAA);
                int bar = (int) ((e.w - 8) * Math.min(1f, shown.getHealth() / shown.getMaxHealth()));
                ctx.fill(x + 4, y + 28, x + 4 + bar, y + 32, 0xFFFF3344);
            }
        }
    }
}
