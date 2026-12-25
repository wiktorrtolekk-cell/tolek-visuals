package pl.visuals;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

// efekty rysowane wlasna geometria, wiec nie zaleza od ustawien czasteczek
public class Fx {
    private static final int[] RGB = {0x33AAFF, 0xFF9922, 0xFFFFFF, 0x44FF66};
    private static final List<Part> PARTS = new ArrayList<>();
    private static int ticks = 0;

    private static class Part {
        double x, y, z, px, py, pz, vx, vy, vz, floor;
        float w, h, d;
        int color, age;
    }

    public static void clear() {
        PARTS.clear();
    }

    public static void tick() {
        ticks++;
        PARTS.removeIf(p -> ++p.age > 60);
        for (Part p : PARTS) {
            p.px = p.x;
            p.py = p.y;
            p.pz = p.z;
            p.vy -= 0.04;
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            if (p.y < p.floor) { // odbicie od ziemi
                p.y = p.floor;
                p.vy *= -0.35;
                p.vx *= 0.7;
                p.vz *= 0.7;
            }
        }
    }

    // glowa, tulow, 2 rece, 2 nogi
    public static void burst(double x, double y, double z) {
        add(x, y, z, 1.75, 0.5f, 0.5f, 0.5f, 0xFFD9A066, 0, 0.45);
        add(x, y, z, 1.15, 0.5f, 0.7f, 0.28f, 0xFF2288CC, 0.3, 0.3);
        add(x, y, z, 1.15, 0.24f, 0.7f, 0.24f, 0xFFD9A066, 1.6, 0.35);
        add(x, y, z, 1.15, 0.24f, 0.7f, 0.24f, 0xFFD9A066, 4.7, 0.35);
        add(x, y, z, 0.4, 0.25f, 0.75f, 0.25f, 0xFF33337A, 2.6, 0.25);
        add(x, y, z, 0.4, 0.25f, 0.75f, 0.25f, 0xFF33337A, 3.7, 0.25);
    }

    private static void add(double x, double y, double z, double height, float w, float h, float d,
                            int color, double angle, double up) {
        Part p = new Part();
        p.x = p.px = x;
        p.y = p.py = y + height;
        p.z = p.pz = z;
        p.vx = Math.cos(angle) * 0.18;
        p.vz = Math.sin(angle) * 0.18;
        p.vy = up;
        p.floor = y + h / 2;
        p.w = w;
        p.h = h;
        p.d = d;
        p.color = color;
        PARTS.add(p);
    }

    public static void render(WorldRenderContext context) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || context.consumers() == null || context.matrixStack() == null) return;
        float delta = context.tickCounter().getTickDelta(false);
        Vec3d cam = context.camera().getPos();
        Matrix4f m = context.matrixStack().peek().getPositionMatrix();
        VertexConsumer v = context.consumers().getBuffer(RenderLayer.getDebugQuads());

        // pozycja gracza wzgledem kamery
        Vec3d p = mc.player.getLerpedPos(delta).subtract(cam);
        double time = ticks + delta;
        int rgb = RGB[Config.color()];

        if (Config.on("aura")) {
            ring(v, m, p, 0.08, 0.9, 0.12, time * 0.1, 0xC0000000 | rgb);
            ring(v, m, p, 0.9 + Math.sin(time * 0.1) * 0.6, 0.75, 0.05, -time * 0.15, 0x90000000 | rgb);
        }
        if (Config.on("smugi")) {
            for (int s = 0; s < 3; s++) {
                for (int i = 0; i < 20; i++) {
                    double t1 = time - i * 0.6, t2 = time - (i + 1) * 0.6;
                    int color = (220 - i * 11) << 24 | rgb;
                    Vec3d a = streak(p, t1, s), b = streak(p, t2, s);
                    quad(v, m, color, a, b, b.add(0, 0.07, 0), a.add(0, 0.07, 0));
                }
            }
        }
        if (Config.on("skrzydla") && !mc.options.getPerspective().isFirstPerson()) {
            wings(v, m, p, MathHelper.lerpAngleDegrees(delta, mc.player.prevBodyYaw, mc.player.bodyYaw), time, rgb);
        }
        for (Part part : PARTS) {
            double x = MathHelper.lerp(delta, part.px, part.x) - cam.x;
            double y = MathHelper.lerp(delta, part.py, part.y) - cam.y;
            double z = MathHelper.lerp(delta, part.pz, part.z) - cam.z;
            box(v, m, x, y, z, part);
        }
    }

    private static Vec3d streak(Vec3d p, double t, int s) {
        double a = t * 0.3 + s * Math.PI * 2 / 3;
        return p.add(Math.cos(a) * 1.2, 0.9 + Math.sin(t * 0.12 + s * 2) * 0.8, Math.sin(a) * 1.2);
    }

    private static void ring(VertexConsumer v, Matrix4f m, Vec3d p, double y, double r, double width, double spin, int color) {
        for (int i = 0; i < 40; i++) {
            if (i % 10 >= 7) continue; // przerwy, zeby bylo widac obrot
            double a = spin + i * Math.PI / 20, b = spin + (i + 1) * Math.PI / 20;
            quad(v, m, color,
                    p.add(Math.cos(a) * r, y, Math.sin(a) * r),
                    p.add(Math.cos(b) * r, y, Math.sin(b) * r),
                    p.add(Math.cos(b) * (r + width), y, Math.sin(b) * (r + width)),
                    p.add(Math.cos(a) * (r + width), y, Math.sin(a) * (r + width)));
        }
    }

    private static void wings(VertexConsumer v, Matrix4f m, Vec3d p, float bodyYaw, double time, int rgb) {
        double yaw = Math.toRadians(bodyYaw);
        Vec3d back = new Vec3d(Math.sin(yaw), 0, -Math.cos(yaw));
        Vec3d side = new Vec3d(Math.cos(yaw), 0, Math.sin(yaw));
        double flap = Math.sin(time * 0.15) * 0.25;
        for (int s = -1; s <= 1; s += 2) {
            Vec3d root = p.add(back.multiply(0.2)).add(0, 1.25, 0);
            for (int i = 0; i < 7; i++) { // piora
                Vec3d a = feather(root, back, side, s, i, flap);
                Vec3d b = feather(root, back, side, s, i + 0.8, flap);
                quad(v, m, (210 - i * 15) << 24 | rgb, root, a, b, root.add(0, -0.1, 0));
            }
        }
    }

    private static Vec3d feather(Vec3d root, Vec3d back, Vec3d side, int s, double i, double flap) {
        double angle = 0.9 - i * 0.28 + flap;
        double length = 1.5 - i * 0.1;
        return root.add(side.multiply(s * Math.cos(angle) * length))
                .add(back.multiply(0.35))
                .add(0, Math.sin(angle) * length, 0);
    }

    private static void box(VertexConsumer v, Matrix4f m, double x, double y, double z, Part p) {
        double x1 = x - p.w / 2, x2 = x + p.w / 2;
        double y1 = y - p.h / 2, y2 = y + p.h / 2;
        double z1 = z - p.d / 2, z2 = z + p.d / 2;
        Vec3d a = new Vec3d(x1, y1, z1), b = new Vec3d(x2, y1, z1), c = new Vec3d(x2, y1, z2), d = new Vec3d(x1, y1, z2);
        Vec3d e = new Vec3d(x1, y2, z1), f = new Vec3d(x2, y2, z1), g = new Vec3d(x2, y2, z2), h = new Vec3d(x1, y2, z2);
        quad(v, m, shade(p.color, 0.5f), a, b, c, d);
        quad(v, m, p.color, e, f, g, h);
        quad(v, m, shade(p.color, 0.8f), a, b, f, e);
        quad(v, m, shade(p.color, 0.8f), d, c, g, h);
        quad(v, m, shade(p.color, 0.65f), a, d, h, e);
        quad(v, m, shade(p.color, 0.65f), b, c, g, f);
    }

    private static int shade(int color, float k) {
        int r = (int) ((color >> 16 & 255) * k);
        int g = (int) ((color >> 8 & 255) * k);
        int b = (int) ((color & 255) * k);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static void quad(VertexConsumer v, Matrix4f m, int color, Vec3d... points) {
        for (Vec3d q : points) {
            v.vertex(m, (float) q.x, (float) q.y, (float) q.z).color(color);
        }
    }
}
