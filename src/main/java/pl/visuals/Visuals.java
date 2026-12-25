package pl.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import java.util.Map;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.EntityHitResult;

public class Visuals implements ClientModInitializer {
    private static final SoundEvent HIT = SoundEvent.of(Identifier.of("tolekvisuals", "hit"));
    private static final SoundEvent KILL = SoundEvent.of(Identifier.of("tolekvisuals", "kill"));

    private final Map<LivingEntity, Integer> attacked = new HashMap<>(); // cel -> tick ataku
    private final Map<Integer, Integer> parts = new HashMap<>();         // id czesci -> tick usuniecia
    private int ticks = 0;
    private int nextId = -1000000;
    private Object lastWorld = null;
    private final Set<Integer> dropped = new HashSet<>();
    private boolean lWasDown = false;

    @Override
    public void onInitializeClient() {
        Config.load();

        // L otwiera panel (takze zamiast ekranu osiagniec, ktory domyslnie jest pod L)
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean down = InputUtil.isKeyPressed(mc.getWindow().getHandle(), GLFW.GLFW_KEY_L);
            if (down && !lWasDown && mc.player != null
                    && (mc.currentScreen == null || mc.currentScreen instanceof AdvancementsScreen)) {
                mc.setScreen(new Editor());
            }
            lWasDown = down;
        });
        // serduszka i iskry przy uderzeniu
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient) {
                if (entity instanceof LivingEntity living) attacked.put(living, ticks);
                if (Config.on("dzwieki")) MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(HIT, 1.0f, 0.7f));
                for (int i = 0; i < 8 && Config.on("czasteczki"); i++) {
                    double x = entity.getParticleX(0.8);
                    double y = entity.getRandomBodyY();
                    double z = entity.getParticleZ(0.8);
                    MinecraftClient.getInstance().particleManager.addParticle(i % 2 == 0 ? ParticleTypes.HEART : ParticleTypes.END_ROD, x, y, z, 0, 0.05, 0);
                }
            }
            return ActionResult.PASS;
        });

        // slad za graczem podczas biegu
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player != null && client.world != null && Config.on("slad") && client.player.isSprinting() && !client.isPaused()) {
                MinecraftClient.getInstance().particleManager.addParticle(ParticleTypes.END_ROD,
                        client.player.getX(), client.player.getY() + 0.1, client.player.getZ(), 0, 0, 0);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(this::tickEffects);

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> drawHud(ctx));
    }

    private void tickEffects(MinecraftClient mc) {
        if (mc.world != lastWorld) { // zmiana swiata
            attacked.clear();
            parts.clear();
            dropped.clear();
            lastWorld = mc.world;
        }
        if (mc.world == null || mc.player == null || mc.isPaused()) return;
        ticks++;

        // aura: dwa wirujace pierscienie czasteczek
        for (int i = 0; i < 2 && Config.on("aura"); i++) {
            double a = ticks * 0.25 + i * Math.PI;
            double h = 1.0 + Math.sin(ticks * 0.1 + i * Math.PI) * 0.8;
            MinecraftClient.getInstance().particleManager.addParticle(Config.auraParticle(),
                    mc.player.getX() + Math.cos(a) * 0.9, mc.player.getY() + h,
                    mc.player.getZ() + Math.sin(a) * 0.9, 0, 0, 0);
        }

        // smugi: 3 linie krazace wokol gracza, kazda na innej wysokosci
        for (int s = 0; s < 3 && Config.on("smugi"); s++) {
            for (int step = 0; step < 6; step++) { // kilka punktow na tick, zeby linia byla ciagla
                double t = ticks + step / 6.0;
                double a = t * 0.35 + s * Math.PI * 2 / 3;
                double h = 0.9 + Math.sin(t * 0.12 + s * 2) * 0.8;
                MinecraftClient.getInstance().particleManager.addParticle(Config.auraParticle(),
                        mc.player.getX() + Math.cos(a) * 1.3, mc.player.getY() + h,
                        mc.player.getZ() + Math.sin(a) * 1.3, 0, 0, 0);
            }
        }

        itemEffects(mc);
        if (Config.on("skrzydla") && !mc.options.getPerspective().isFirstPerson() && ticks % 3 == 0) wings(mc);

        // zabicie: cel, ktory niedawno uderzyles, umarl
        attacked.entrySet().removeIf(e -> {
            LivingEntity t = e.getKey();
            // na czesci serwerow cel znika zamiast umrzec, wiec liczy sie tez znikniecie z malym HP
            boolean gone = t.isRemoved() && ticks - e.getValue() <= 20 && t.getHealth() <= 8;
            if (t.isDead() || gone) {
                if (Config.on("orbkill")) orb(mc, e.getKey());
                if (Config.on("rozpad")) breakApart(mc, e.getKey());
                else if (Config.on("dzwieki")) mc.getSoundManager().play(PositionedSoundInstance.master(KILL, 1.0f, 1.0f));
                return true;
            }
            return ticks - e.getValue() > 100;
        });

        parts.entrySet().removeIf(e -> {
            if (ticks < e.getValue()) return false;
            mc.world.removeEntity(e.getKey(), Entity.RemovalReason.DISCARDED);
            return true;
        });
    }

    // swiecace itemy i spirala przy wyrzuconej rzeczy
    private void itemEffects(MinecraftClient mc) {
        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof ItemEntity item) || parts.containsKey(item.getId())) continue;
            item.setGlowing(Config.on("glow"));
            if (!Config.on("wyrzut")) continue;
            if (item.age <= 2 && item.squaredDistanceTo(mc.player) < 6) dropped.add(item.getId());
            if (dropped.contains(item.getId()) && item.age < 30) {
                double a = item.age * 0.8;
                for (int i = 0; i < 2; i++) {
                    MinecraftClient.getInstance().particleManager.addParticle(ParticleTypes.END_ROD,
                            item.getX() + Math.cos(a + i * Math.PI) * 0.4, item.getY() + 0.2 + item.age % 10 * 0.05,
                            item.getZ() + Math.sin(a + i * Math.PI) * 0.4, 0, 0.01, 0);
                }
            }
        }
    }

    // dwa skrzydla z czasteczek za plecami (widoczne pod F5)
    private void wings(MinecraftClient mc) {
        var p = mc.player;
        double yaw = Math.toRadians(p.bodyYaw);
        double backX = Math.sin(yaw), backZ = -Math.cos(yaw);
        double sideX = Math.cos(yaw), sideZ = Math.sin(yaw);
        double flap = Math.sin(ticks * 0.2) * 0.15;
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 1; i <= 8; i++) {
                double out = i * 0.16;
                double top = 1.3 + Math.sin(i / 8.0 * Math.PI) * 0.5 + flap * i / 4.0;
                for (int k = 0; k < 2; k++) {
                    MinecraftClient.getInstance().particleManager.addParticle(ParticleTypes.ELECTRIC_SPARK,
                            p.getX() + backX * 0.35 + sideX * out * side, p.getY() + top - k * 0.35,
                            p.getZ() + backZ * 0.35 + sideZ * out * side, 0, 0, 0);
                }
            }
        }
    }

    // kula energii w miejscu zabicia i promien od gracza
    private void orb(MinecraftClient mc, LivingEntity target) {
        double x = target.getX(), y = target.getY() + 1, z = target.getZ();
        for (int i = 0; i < 120; i++) {
            double h = 1 - 2 * (i + 0.5) / 120;
            double r = Math.sqrt(1 - h * h);
            double a = i * 2.39996;
            double dx = Math.cos(a) * r, dz = Math.sin(a) * r;
            MinecraftClient.getInstance().particleManager.addParticle(ParticleTypes.END_ROD, x + dx, y + h, z + dz, dx * 0.04, h * 0.04, dz * 0.04);
        }
        var p = mc.player;
        for (int i = 1; i <= 30; i++) {
            double t = i / 30.0;
            MinecraftClient.getInstance().particleManager.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    p.getX() + (x - p.getX()) * t, p.getY() + 1 + (y - p.getY() - 1) * t,
                    p.getZ() + (z - p.getZ()) * t, 0, 0, 0);
        }
    }

    private void breakApart(MinecraftClient mc, LivingEntity target) {
        // glowa, tulow, 2 rece, 2 nogi
        ItemStack[] pieces = {
                new ItemStack(Items.SKELETON_SKULL), new ItemStack(Items.LEATHER_CHESTPLATE),
                new ItemStack(Items.BONE), new ItemStack(Items.BONE),
                new ItemStack(Items.LEATHER_BOOTS), new ItemStack(Items.LEATHER_BOOTS)
        };
        for (int i = 0; i < pieces.length; i++) {
            double a = i * Math.PI / 3;
            ItemEntity part = new ItemEntity(mc.world, target.getX(), target.getY() + 1.0, target.getZ(),
                    pieces[i], Math.cos(a) * 0.25, 0.35, Math.sin(a) * 0.25);
            part.setId(nextId--);
            mc.world.addEntity(part);
            parts.put(part.getId(), ticks + 40);
        }
        target.setInvisible(true);
        if (Config.on("dzwieki")) mc.getSoundManager().play(PositionedSoundInstance.master(KILL, 1.0f, 1.0f));
    }

    private void drawHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        if (Config.on("hud") && !(mc.currentScreen instanceof Editor)) Hud.draw(ctx, false);

        // czerwona ramka wokol celownika, gdy celujesz w moba lub gracza
        if (Config.on("celownik") && mc.crosshairTarget instanceof EntityHitResult && mc.options.getPerspective().isFirstPerson()) {
            int cx = ctx.getScaledWindowWidth() / 2;
            int cy = ctx.getScaledWindowHeight() / 2;
            ctx.drawBorder(cx - 7, cy - 7, 14, 14, 0xFFFF3333);
        }
    }
}
