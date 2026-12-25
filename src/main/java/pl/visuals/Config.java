package pl.visuals;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class Config {
    public static final String[] OPTIONS = {"hud", "czasteczki", "slad", "aura", "rozpad", "dzwieki", "celownik", "zbroja", "smugi", "glow", "wyrzut", "skrzydla", "orbkill"};
    public static final String[] COLORS = {"niebieska", "pomaranczowa", "biala", "zielona"};
    private static final Properties PROPS = new Properties();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("tolekvisuals.properties");
    }

    public static void load() {
        try (Reader r = Files.newBufferedReader(file())) {
            PROPS.load(r);
        } catch (IOException ignored) {
            // brak pliku przy pierwszym uruchomieniu
        }
    }

    public static void save() {
        try (Writer w = Files.newBufferedWriter(file())) {
            PROPS.store(w, "Tolek Visuals");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static boolean on(String key) {
        return !"false".equals(PROPS.getProperty(key));
    }

    public static void toggle(String key) {
        PROPS.setProperty(key, String.valueOf(!on(key)));
        save();
    }

    public static int num(String key, int def) {
        try {
            return Integer.parseInt(PROPS.getProperty(key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static void set(String key, int value) {
        PROPS.setProperty(key, String.valueOf(value));
    }

    public static int color() {
        try {
            return Math.floorMod(Integer.parseInt(PROPS.getProperty("kolor", "0")), COLORS.length);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void nextColor() {
        PROPS.setProperty("kolor", String.valueOf((color() + 1) % COLORS.length));
        save();
    }

    public static SimpleParticleType auraParticle() {
        return switch (color()) {
            case 1 -> ParticleTypes.FLAME;
            case 2 -> ParticleTypes.END_ROD;
            case 3 -> ParticleTypes.HAPPY_VILLAGER;
            default -> ParticleTypes.SOUL_FIRE_FLAME;
        };
    }
}
