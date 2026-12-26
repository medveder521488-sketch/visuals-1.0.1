package dev.visualcustomizer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Everything drawn by the mod itself. Index 0 always means "nothing". */
public final class Catalog {
    public static final String[] SWORDS = {"Обычный", "Void катана", "Аметист", "Сакура", "Ледяной", "Кровавая луна",
            "Золотой клинок", "Токсик", "Призрак", "Пламя", "Галактика", "Киберсабля", "Чёрная роза"};
    public static final String[] SKINS = {"Свой", "Void худи", "Белый демон", "Неон", "Сакура"};
    public static final String[] WINGS = {"Нет", "Ангел", "Демон", "Void"};
    public static final String[] HATS = {"Нет", "Корона", "Цилиндр", "Рожки", "Санта"};
    public static final String[] HALOS = {"Нет", "Золотой", "Белый", "Фиолетовый"};
    public static final String[] SKIES = {"Обычное", "Pure Void", "Звёзды", "Аврора", "Алый закат",
            "Кровавая луна", "Туманность", "Синяя зима"};

    // blade, edge, guard, shape (0 straight, 1 katana, 2 broad, 3 jagged, 4 energy)
    private static final int[][] SWORD = {
            {0x111111, 0xFFFFFF, 0x333333, 1}, {0x7B3FE4, 0xD9B8FF, 0x2A1050, 3}, {0xFF8FC0, 0xFFE3F0, 0x7A2E4E, 1},
            {0x6FD3FF, 0xEFFFFF, 0x1C5A80, 0}, {0x8A0010, 0xFF3348, 0x1A0004, 2}, {0xE0A100, 0xFFF0A0, 0x6B4A00, 2},
            {0x39C400, 0xC8FF5A, 0x143D00, 3}, {0xB8C4D0, 0xFFFFFF, 0x4A5260, 4}, {0xFF5A00, 0xFFD000, 0x5A1500, 3},
            {0x2B1B6B, 0xFF6AD5, 0x0E0830, 2}, {0x00E5FF, 0xFF2BD6, 0x202028, 4}, {0x141014, 0xB0103A, 0x1E5A2A, 1}};
    // skin, hair/hood, clothes, accent, eyes
    private static final int[][] SKIN = {
            {0xD9B49A, 0x0A0A0A, 0x111111, 0x3A3A3A, 0xFFFFFF}, {0xEDEDED, 0xFFFFFF, 0x0D0D0D, 0xD0021B, 0xFF1030},
            {0x1A1A22, 0x101018, 0x14141C, 0x00F5D4, 0x00F5D4}, {0xF2C9B8, 0xFF8FC0, 0x2A2030, 0xFFC2DD, 0x8A2E5A}};

    private static boolean created;

    public static Identifier sword(int i) { create(); return Identifier.of("visualcustomizer", "sword_" + i); }
    public static Identifier skin(int i) { create(); return Identifier.of("visualcustomizer", "skin_" + i); }

    private static void create() {
        if (created) return;
        created = true;
        var textures = MinecraftClient.getInstance().getTextureManager();
        for (int i = 1; i < SWORDS.length; i++)
            textures.registerTexture(Identifier.of("visualcustomizer", "sword_" + i), new NativeImageBackedTexture(swordImage(i)));
        for (int i = 1; i < SKINS.length; i++)
            textures.registerTexture(Identifier.of("visualcustomizer", "skin_" + i), new NativeImageBackedTexture(skinImage(i)));
    }

    private static final java.util.Map<Integer, List<float[]>> VOXELS = new java.util.HashMap<>();

    /** One box per sword pixel; the blade is thicker than its edges. yUp is for the hand, otherwise GUI. */
    public static List<float[]> swordBoxes(int i, boolean yUp) {
        return VOXELS.computeIfAbsent(i * 2 + (yUp ? 1 : 0), key -> {
            List<float[]> out = new ArrayList<>();
            try (NativeImage img = swordImage(i)) {
                for (int x = 0; x < 16; x++)
                    for (int y = 0; y < 16; y++) {
                        int argb = img.getColorArgb(x, y);
                        if (argb >>> 24 == 0) continue;
                        float depth = (argb & 0xFFFFFF) == SWORD[i - 1][0] ? 2.4f : 1.4f;
                        out.add(new float[]{x, yUp ? 15 - y : y, 8 - depth / 2, 1, 1, depth, argb & 0xFFFFFF});
                    }
            }
            return out;
        });
    }

    public static NativeImage swordImage(int i) {
        int[] c = SWORD[i - 1];
        NativeImage img = new NativeImage(16, 16, true);
        for (int t = 5; t <= 14; t++) {             // diagonal blade
            px(img, t, 15 - t, c[0]);
            if (t < 14) {
                px(img, t, 14 - t, c[1]);
                if (c[3] != 1) px(img, t + 1, 15 - t, c[1]);
            }
            if (c[3] == 2 && t < 13) { px(img, t + 2, 15 - t, c[0]); px(img, t, 13 - t, c[0]); }
            if (c[3] == 3 && t % 2 == 0 && t < 13) { px(img, t + 2, 15 - t, c[0]); px(img, t, 13 - t, c[0]); }
            if (c[3] == 4 && t % 3 == 0 && t < 13) { px(img, t + 3, 15 - t, c[1]); px(img, t, 12 - t, c[1]); }
        }
        for (int k = -2; k <= 2; k++) px(img, 4 + k, 11 + k, c[2]); // guard
        for (int t = 1; t <= 3; t++) px(img, t, 15 - t, 0x1A1A1A);  // grip
        px(img, 0, 15, c[1]);
        return img;
    }

    private static void px(NativeImage img, int x, int y, int rgb) { img.setColorArgb(x, y, 0xFF000000 | rgb); }

    private static void rect(NativeImage img, int x, int y, int w, int h, int rgb) {
        for (int i = x; i < x + w; i++) for (int j = y; j < y + h; j++) px(img, i, j, rgb);
    }

    private static NativeImage skinImage(int i) {
        int[] c = SKIN[i - 1];
        NativeImage img = new NativeImage(64, 64, true);
        rect(img, 0, 0, 32, 16, c[1]);                                    // head
        rect(img, 8, 10, 8, 6, c[0]);                                     // face
        rect(img, 9, 12, 2, 1, c[4]); rect(img, 13, 12, 2, 1, c[4]);      // eyes
        rect(img, 16, 16, 24, 16, c[2]);                                  // body
        rect(img, 23, 20, 2, 7, c[3]);
        for (int[] arm : new int[][]{{40, 16}, {32, 48}}) {
            rect(img, arm[0], arm[1], 16, 16, c[2]);
            rect(img, arm[0], arm[1] + 13, 16, 3, c[0]);
        }
        for (int[] leg : new int[][]{{0, 16}, {16, 48}}) {
            rect(img, leg[0], leg[1], 16, 16, 0x101010);
            rect(img, leg[0], leg[1] + 13, 16, 3, c[3]);                  // shoes
        }
        return img;
    }

    /** Boxes {x, y, z, w, h, d, rgb} in model pixels; negative y is up, positive z is back. */
    public static List<float[]> wings(int i) {
        List<float[]> out = new ArrayList<>();
        if (i == 0) return out;
        int main = new int[]{0xF4F4F4, 0x8A0A14, 0x0B0B0F}[i - 1];
        int tip = new int[]{0xCFCFD8, 0x2A0004, 0x7B3FE4}[i - 1];
        float[] top = {0, -2, -4, -5, -5, -4, -2};
        float[] len = {5, 7, 9, 11, 9, 11, 7};
        for (int side : new int[]{-1, 1})
            for (int k = 0; k < top.length; k++) {
                float x = side > 0 ? 1 + k * 2 : -3 - k * 2;
                out.add(new float[]{x, top[k] + 2, 2 + k % 2 * 0.6f, 2, len[k] - 2, 1.6f, main});
                out.add(new float[]{x, top[k] + 1, 3.6f, 2, 3, 1.8f, tip});
                out.add(new float[]{x, top[k] + len[k], 2 + k % 2 * 0.6f, 2, 2, 1.6f, tip});
            }
        return out;
    }

    /** Head space: the head spans x -4..4 and y -8..0. */
    public static List<float[]> hat(int i) {
        List<float[]> out = new ArrayList<>();
        switch (i) {
            case 1 -> {
                out.add(new float[]{-4.5f, -10, -4.5f, 9, 2, 9, 0xFFC928});
                for (float x : new float[]{-4.5f, -1, 2.5f}) out.add(new float[]{x, -12, -4.5f, 2, 2, 2, 0xFFC928});
            }
            case 2 -> {
                out.add(new float[]{-6, -9, -6, 12, 1, 12, 0x0A0A0A});
                out.add(new float[]{-4, -16, -4, 8, 7, 8, 0x111111});
                out.add(new float[]{-4.1f, -11, -4.1f, 8.2f, 1.5f, 8.2f, 0x7B3FE4});
            }
            case 3 -> {
                for (float x : new float[]{-4, 2}) out.add(new float[]{x, -11, -2, 2, 3, 2, 0x8A0A14});
                for (float x : new float[]{-5, 3}) out.add(new float[]{x, -13, -2, 2, 2, 2, 0xD0021B});
            }
            case 4 -> {
                out.add(new float[]{-4.5f, -9.5f, -4.5f, 9, 2, 9, 0xFFFFFF});
                out.add(new float[]{-3.5f, -12, -3.5f, 7, 3, 7, 0xC8102E});
                out.add(new float[]{-1, -14, -1, 6, 2, 4, 0xC8102E});
                out.add(new float[]{4, -13, -1, 3, 3, 3, 0xFFFFFF});
            }
            default -> {}
        }
        return out;
    }

    public static List<float[]> halo(int i) {
        List<float[]> out = new ArrayList<>();
        if (i == 0) return out;
        int color = new int[]{0xFFD84A, 0xFFFFFF, 0xA070FF}[i - 1];
        for (int k = 0; k < 28; k++) {
            double a = k * Math.PI / 14;
            out.add(new float[]{(float) Math.cos(a) * 4.5f - 1, -15, (float) Math.sin(a) * 4.5f - 1, 1.6f, 1.4f, 1.6f, color});
        }
        return out;
    }
}
