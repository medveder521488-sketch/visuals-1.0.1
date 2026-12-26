package dev.visualcustomizer;

import dev.visualcustomizer.mixin.SpriteContentsAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.texture.SpriteContents;
import net.minecraft.util.Identifier;

import java.util.Map;
import java.util.WeakHashMap;

/** Recolours and shortens the frames of the animated fire sprites. */
public final class FireStyle {
    public static final String[] NAMES = {"Обычный", "Синий", "Фиолет", "Токсик", "Белый"};
    public static final int[][] COLORS = {{0xFF3B00, 0xFFD000}, {0x0060FF, 0x8FF6FF}, {0x5A14C8, 0xE0A0FF},
            {0x0A8A1A, 0xC8FF5A}, {0x777788, 0xFFFFFF}};
    private static final Map<SpriteContents, int[][]> ORIGINALS = new WeakHashMap<>();

    public static void apply() {
        var atlas = MinecraftClient.getInstance().getBakedModelManager().getAtlas(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
        for (String name : new String[]{"block/fire_0", "block/fire_1"}) {
            SpriteContents contents = atlas.getSprite(Identifier.ofVanilla(name)).getContents();
            NativeImage[] levels = ((SpriteContentsAccessor) contents).visualcustomizer$getImages();
            int[][] original = ORIGINALS.computeIfAbsent(contents, k -> copy(levels));
            int style = ModConfig.get().fire;
            for (int l = 0; l < levels.length; l++) {
                NativeImage img = levels[l];
                int frame = Math.max(1, contents.getHeight() >> l);
                for (int y = 0; y < img.getHeight(); y++) {
                    for (int x = 0; x < img.getWidth(); x++) {
                        int argb = original[l][y * img.getWidth() + x];
                        if (style != 0) {
                            float light = Math.max(argb >> 16 & 255, argb >> 8 & 255) / 255f;
                            argb = argb & 0xFF000000 | mix(COLORS[style][0], COLORS[style][1], light * light);
                        }
                        if (y % frame < frame / 2) argb &= 0x00FFFFFF; // every style is short
                        img.setColorArgb(x, y, argb);
                    }
                }
            }
        }
    }

    private static int[][] copy(NativeImage[] levels) {
        int[][] out = new int[levels.length][];
        for (int l = 0; l < levels.length; l++) {
            NativeImage img = levels[l];
            out[l] = new int[img.getWidth() * img.getHeight()];
            for (int i = 0; i < out[l].length; i++) out[l][i] = img.getColorArgb(i % img.getWidth(), i / img.getWidth());
        }
        return out;
    }

    private static int mix(int a, int b, float t) {
        int r = (int) ((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) ((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        return r << 16 | g << 8 | (int) ((a & 255) * (1 - t) + (b & 255) * t);
    }
}
