package dev.visualcustomizer;

import dev.visualcustomizer.mixin.SpriteAtlasAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class PackTextureManager {
    public static final List<String> SLOTS = List.of(
            "item/wooden_sword", "item/stone_sword", "item/iron_sword", "item/golden_sword",
            "item/diamond_sword", "item/netherite_sword", "item/totem_of_undying",
            "environment/sun", "environment/moon_phases");
    private static final String LOGO_PATH = "assets/visualcustomizer/textures/loading_logo.png";

    private static final Map<String, Path> PACKS = new TreeMap<>();
    private static final Set<String> OVERRIDDEN = new HashSet<>();
    private static Identifier logoId;
    private static int logoW, logoH;
    private static boolean logoTried;

    public static void scan() {
        PACKS.clear();
        Path root = MinecraftClient.getInstance().getResourcePackDir();
        try (Stream<Path> files = Files.list(root)) {
            files.filter(p -> Files.isDirectory(p) || p.toString().toLowerCase(Locale.ROOT).endsWith(".zip"))
                 .forEach(p -> PACKS.put(p.getFileName().toString(), p));
        } catch (IOException e) {
            System.err.println("[VisualCustomizer] Pack scan failed: " + e);
        }
    }

    private static String assetPath(String slot) { return "assets/minecraft/textures/" + slot + ".png"; }

    private static boolean has(Path pack, String entry) {
        if (Files.isDirectory(pack)) return Files.isRegularFile(pack.resolve(entry));
        try (ZipFile zip = new ZipFile(pack.toFile())) {
            return zip.getEntry(entry) != null;
        } catch (IOException e) {
            return false;
        }
    }

    /** "" (default) followed by every pack that contains this slot. */
    public static List<String> choices(String slot) {
        List<String> out = new ArrayList<>(List.of(""));
        PACKS.forEach((name, path) -> { if (has(path, assetPath(slot))) out.add(name); });
        return out;
    }

    public static List<String> logoChoices() {
        List<String> out = new ArrayList<>(List.of(""));
        PACKS.forEach((name, path) -> { if (has(path, LOGO_PATH) || has(path, "pack.png")) out.add(name); });
        return out;
    }

    private static NativeImage read(String packName, String entry) {
        Path pack = PACKS.get(packName);
        if (pack == null || !has(pack, entry)) return null;
        try {
            if (Files.isDirectory(pack)) {
                try (InputStream in = Files.newInputStream(pack.resolve(entry))) { return NativeImage.read(in); }
            }
            try (ZipFile zip = new ZipFile(pack.toFile())) {
                ZipEntry e = zip.getEntry(entry);
                try (InputStream in = zip.getInputStream(e)) { return NativeImage.read(in); }
            }
        } catch (IOException e) {
            System.err.println("[VisualCustomizer] Bad texture " + entry + " in " + packName + ": " + e);
            return null;
        }
    }

    private static NativeImage vanilla(String slot) {
        Identifier id = Identifier.ofVanilla("textures/" + slot + ".png");
        var res = MinecraftClient.getInstance().getResourceManager().getResource(id);
        if (res.isEmpty()) return null;
        try (InputStream in = res.get().getInputStream()) {
            return NativeImage.read(in);
        } catch (IOException e) {
            return null;
        }
    }

    public static void applyAll() {
        SLOTS.forEach(PackTextureManager::apply);
        applySwordSkin();
        applySnowyBlocks();
        FireStyle.apply();
        reloadLogo();
    }

    public static void apply(String slot) {
        String pack = ModConfig.get().textures.getOrDefault(slot, "");
        NativeImage custom = pack.isEmpty() ? null : read(pack, assetPath(slot));
        if (slot.startsWith("environment/")) {
            // Stand-alone textures: replace the whole GPU texture.
            Identifier id = Identifier.ofVanilla("textures/" + slot + ".png");
            var textures = MinecraftClient.getInstance().getTextureManager();
            if (custom != null) {
                textures.registerTexture(id, new NativeImageBackedTexture(custom));
                OVERRIDDEN.add(slot);
            } else if (OVERRIDDEN.remove(slot)) {
                textures.destroyTexture(id); // reloads lazily from the active packs
            }
            return;
        }
        if (custom == null && !OVERRIDDEN.remove(slot)) return;
        if (custom != null) OVERRIDDEN.add(slot);
        writeSprite(slot, custom != null ? custom : vanilla(slot));
    }

    public static void applySwordSkin() {
        int skin = ModConfig.get().swordSkin;
        for (String slot : SLOTS) {
            if (!slot.endsWith("_sword")) continue;
            if (skin == 0) {
                apply(slot);
            } else {
                OVERRIDDEN.add(slot);
                writeSprite(slot, Catalog.swordImage(skin));
            }
        }
    }

    public static void applySnowyBlocks() {
        swapBlock("block/grass_block_top", "block/snow");
        swapBlock("block/grass_block_side", "block/grass_block_snow");
    }

    private static void swapBlock(String target, String source) {
        boolean on = ModConfig.get().snowyBlocks;
        if (!on && !OVERRIDDEN.remove(target)) return;
        if (on) OVERRIDDEN.add(target);
        writeSprite(target, vanilla(on ? source : target));
    }

    /** Overwrites one sprite's pixels in the block/item atlas. Closes the source image. */
    private static void writeSprite(String spriteName, NativeImage source) {
        if (source == null) return;
        try (source) {
            SpriteAtlasTexture atlas = MinecraftClient.getInstance().getBakedModelManager()
                    .getAtlas(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
            Sprite sprite = atlas.getSprite(Identifier.ofVanilla(spriteName));
            if (!sprite.getContents().getId().getPath().equals(spriteName)) return;
            int width = sprite.getContents().getWidth();
            int height = sprite.getContents().getHeight();
            int frameH = Math.min(source.getHeight(), source.getWidth()); // first animation frame
            atlas.bindTexture();
            int mips = ((SpriteAtlasAccessor) atlas).visualcustomizer$getMipLevel();
            for (int level = 0; level <= mips; level++) {
                int w = width >> level, h = height >> level;
                if (w == 0 || h == 0) break;
                try (NativeImage scaled = new NativeImage(w, h, false)) {
                    for (int y = 0; y < h; y++) {
                        for (int x = 0; x < w; x++) { // nearest neighbour keeps pixel art sharp
                            scaled.setColorArgb(x, y, source.getColorArgb(x * source.getWidth() / w, y * frameH / h));
                        }
                    }
                    scaled.upload(level, sprite.getX() >> level, sprite.getY() >> level, false);
                }
            }
        }
    }

    public static void reloadLogo() {
        if (logoId != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(logoId);
        logoId = null;
        logoTried = false;
    }

    /** Lazy, because the splash screen can render before the first client tick. */
    public static Identifier logo() {
        if (logoTried) return logoId;
        logoTried = true;
        NativeImage image = null;
        String pack = ModConfig.get().logoPack;
        if (!pack.isEmpty()) {
            if (PACKS.isEmpty()) scan();
            image = read(pack, LOGO_PATH);
            if (image == null) image = read(pack, "pack.png");
        }
        if (image == null) {
            try (InputStream in = Files.newInputStream(ModConfig.dir().resolve("loading_logo.png"))) {
                image = NativeImage.read(in);
            } catch (IOException ignored) {
                return null;
            }
        }
        logoW = image.getWidth();
        logoH = image.getHeight();
        logoId = Identifier.of(VisualCustomizerClient.ID, "loading_logo");
        MinecraftClient.getInstance().getTextureManager().registerTexture(logoId, new NativeImageBackedTexture(image));
        return logoId;
    }

    public static int logoWidth() { return logoW; }
    public static int logoHeight() { return logoH; }
}
