package dev.visualcustomizer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class ModConfig {
    public static class Viewmodel {
        public float x, y, z, pitch, yaw, roll;
        public float scale = 1f;
    }

    public Map<String, String> textures = new HashMap<>(); // slot -> pack file name
    public Viewmodel sword = new Viewmodel();
    public Viewmodel totem = new Viewmodel();
    public int swordSkin, skin, wings, hat, halo, sky;
    public boolean espOn = true, hudOn = true, watermark = true, infoHud = true, coordsHud = true;
    public int accent;
    public float espSpeed = 1f, espRadius = 1f;
    public float[][] hudPos = {{0.62f, 0.62f}, {0.01f, 0.02f}, {0.99f, 0.02f}, {0.01f, 0.1f}};
    public boolean deepSnow;
    public float snowDepth = 1f, snowRange = 1f;
    public int font, fire, death;
    public boolean fog;
    public int fogColor = 0x8A7BFF;
    public float fogStart = 8f, fogEnd = 96f;
    public boolean totemPop = true;
    public float totemPopScale = 0.5f;

    public boolean customLoading = true;
    public String logoPack = "";            // empty = config/visualcustomizer/loading_logo.png
    public int loadingColor = 0x101828;
    public int logoWidth = 200;
    public boolean skyTint = false;
    public int skyR = 120, skyG = 160, skyB = 220;

    public boolean menuSnow = true;
    public int flakeCount = 150;
    public float fallSpeed = 1f;
    public boolean worldSnow, snowyColors, snowyBlocks;
    public int worldFlakes = 1500;
    public float flakeSize = 0.16f;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ModConfig instance;

    public static Path dir() { return FabricLoader.getInstance().getConfigDir().resolve("visualcustomizer"); }
    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("visualcustomizer.json"); }

    public static ModConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static void load() {
        instance = new ModConfig();
        try {
            Files.createDirectories(dir());
            if (Files.exists(file())) {
                ModConfig read = GSON.fromJson(Files.readString(file()), ModConfig.class);
                if (read != null) instance = read;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[VisualCustomizer] Could not load config: " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(get()));
        } catch (IOException e) {
            System.err.println("[VisualCustomizer] Could not save config: " + e);
        }
    }
}
