package dev.visualcustomizer.gui;

import dev.visualcustomizer.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.List;
import java.util.function.Consumer;

public class VoidScreen extends Screen {
    private static final String[] TABS = {"Sword", "Skins", "Cosmetics", "Sky", "Fog", "Target ESP", "Target HUD", "HUD", "Snow", "Fire", "Font", "Death", "Settings"};
    // categories: 0 swords, 1 skins, 2 wings, 3 hats, 4 halos, 5 skies
    private static final String[][] ITEMS = {Catalog.SWORDS, Catalog.SKINS, Catalog.WINGS, Catalog.HATS, Catalog.HALOS, Catalog.SKIES,
            FireStyle.NAMES, Fonts.NAMES, DeathEffects.NAMES};
    private static final int[] PRESETS = {0x000000, 0xFFFFFF, 0x8A7BFF, 0xFF4F81, 0x39D98A, 0x4FB3FF, 0xFF8A1E, 0x5A0010};
    private static int tab;
    private final Screen parent;
    private int left, top, drag;
    private float hue, sat, val;
    private TextFieldWidget hex;

    public VoidScreen(Screen parent) {
        super(Text.literal("VisualCustomizer"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        left = width / 2 - 200;
        top = height / 2 - 120;
        hex = null;
        drag = 0;
        if (tab == 4) {
            readHsv(ModConfig.get().fogColor);
            hex = new TextFieldWidget(textRenderer, left + 190, top + 120, 60, 16, Text.literal("HEX"));
            hex.setMaxLength(6);
            hex.setText(String.format("%06X", ModConfig.get().fogColor));
            hex.setChangedListener(s -> {
                if (s.matches("[0-9a-fA-F]{6}")) {
                    ModConfig.get().fogColor = Integer.parseInt(s, 16);
                    readHsv(ModConfig.get().fogColor);
                }
            });
            addSelectableChild(hex);
        }
    }

    private void readHsv(int rgb) {
        float[] hsv = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        hue = hsv[0];
        sat = hsv[1];
        val = hsv[2];
    }

    // ---------- item cards ----------

    private int[] categories() {
        return switch (tab) {
            case 0 -> new int[]{0};
            case 1 -> new int[]{1};
            case 2 -> new int[]{2, 3, 4};
            case 3 -> new int[]{5};
            case 9 -> new int[]{6};
            case 10 -> new int[]{7};
            case 11 -> new int[]{8};
            default -> new int[0];
        };
    }

    /** {x, y, width, height} */
    private int[] cell(int cat, int i) {
        if (tab == 2) return new int[]{left + 92 + i * 39, top + 12 + (cat - 2) * 68, 37, 58};
        if (ITEMS[cat].length > 8) return new int[]{left + 92 + i % 4 * 50, top + 12 + i / 4 * 50, 47, 47};
        return new int[]{left + 92 + i % 3 * 66, top + 12 + i / 3 * 66, 62, 62};
    }

    private int selected(int cat) {
        ModConfig c = ModConfig.get();
        return new int[]{c.swordSkin, c.skin, c.wings, c.hat, c.halo, c.sky, c.fire, c.font, c.death}[cat];
    }

    private void select(int cat, int i) {
        ModConfig c = ModConfig.get();
        switch (cat) {
            case 0 -> { c.swordSkin = i; PackTextureManager.applySwordSkin(); }
            case 1 -> c.skin = i;
            case 2 -> c.wings = i;
            case 3 -> c.hat = i;
            case 4 -> c.halo = i;
            case 5 -> c.sky = i;
            case 6 -> { c.fire = i; FireStyle.apply(); }
            case 7 -> c.font = i;
            default -> c.death = i;
        }
        ModConfig.save();
    }

    // ---------- drawing ----------

    @Override
    public void renderBackground(DrawContext g, int mx, int my, float delta) {
        applyBlur();
        g.fill(0, 0, width, height, 0x40000000);
    }

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        glass(g, left, top, 400, 240, 0x8C0A0A10, 10);
        g.drawTextWithShadow(textRenderer, Fonts.of("VisualCustomizer"), left + 6, top + 12, 0xFFFFFF);
        for (int i = 0; i < TABS.length; i++) {
            int y = top + 28 + i * 16;
            if (i == tab) glass(g, left + 6, y, 78, 15, 0x40FFFFFF, 6);
            g.drawTextWithShadow(textRenderer, Fonts.of(TABS[i]), left + 14, y + 3, i == tab ? 0xFFFFFF : 0xB8B8C0);
        }
        if (tab == 4) {
            fogEditor(g, mx, my, delta);
            return;
        }
        if (tab > 4 && tab < 9) {
            targetTab(g);
            return;
        }
        for (int cat : categories()) {
            for (int i = 0; i < ITEMS[cat].length; i++) {
                int[] r = cell(cat, i);
                boolean on = selected(cat) == i;
                boolean hover = inside(mx, my, r[0], r[1], r[2], r[3]);
                glass(g, r[0], r[1], r[2], r[3], on ? 0x48FFFFFF : hover ? 0x2CFFFFFF : 0x14FFFFFF, 7);
                icon(g, cat, i, r[0] + r[2] / 2, r[1] + (r[3] - 12) / 2);
                g.drawCenteredTextWithShadow(textRenderer, cat == 7 ? Fonts.of(ITEMS[cat][i], i) : Fonts.fit(textRenderer, ITEMS[cat][i], r[2] - 2),
                        r[0] + r[2] / 2, r[1] + r[3] - 11, on ? 0xFFFFFF : 0x999999);
            }
        }
        preview(g, left + 294, top + 12, mx, my);
        if (tab == 11) toggleButton(g, "Тест в мире", left + 94, top + 150);
    }

    private void preview(DrawContext g, int x, int y, int mx, int my) {
        glass(g, x, y, 96, 196, 0x18FFFFFF, 8);
        int cat = categories()[0];
        String name = tab == 2 ? "Твой образ" : ITEMS[cat][selected(cat)];
        g.drawCenteredTextWithShadow(textRenderer, Fonts.fit(textRenderer, name, 92), x + 48, y + 8, 0xFFFFFF);
        if (tab == 11) {
            deathPreview(g, x, y);
        } else if (tab == 2) {
            mannequin(g, x + 48, y + 112);
        } else if (tab == 1 && client.player != null) {
            InventoryScreen.drawEntity(g, x + 2, y + 24, x + 94, y + 190, 55, 0.0625f, mx, my, client.player);
        } else {
            g.getMatrices().push();
            g.getMatrices().translate(x + 48, y + 100, 0);
            g.getMatrices().scale(2f, 2f, 1f);
            icon(g, cat, selected(cat), 0, 0);
            g.getMatrices().pop();
        }
    }

    private void toggleButton(DrawContext g, String name, int x, int y) {
        glass(g, x, y, 160, 20, 0x80704CFF, 6);
        g.drawCenteredTextWithShadow(textRenderer, Fonts.of(name), x + 80, y + 6, 0xFFFFFF);
    }

    /** The selected death animation, looping and slowly turning. */
    private void deathPreview(DrawContext g, int x, int y) {
        int type = ModConfig.get().death;
        if (type == 0) return;
        float time = Util.getMeasuringTimeMs() % (long) (DeathEffects.LENGTH * 1000) / 1000f;
        var m = g.getMatrices();
        g.enableScissor(x + 2, y + 20, x + 94, y + 194);
        m.push();
        m.translate(x + 48, y + 150, 150f);
        m.scale(1.7f * 16f, -1.7f * 16f, 1.7f * 16f);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(15f));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(MathHelper.sin(Util.getMeasuringTimeMs() / 2000f) * 30f));
        g.draw(consumers -> DeathEffects.draw(m, consumers.getBuffer(RenderLayer.getDebugQuads()), type, time));
        m.pop();
        g.disableScissor();
    }

    // ---------- fog tab: SV square at (92,34) 90x90, hue bar, distance sliders ----------

    private void fogEditor(DrawContext g, int mx, int my, float delta) {
        ModConfig c = ModConfig.get();
        int x = left + 94, y = top + 34;
        glass(g, x, top + 10, 78, 18, c.fog ? 0x80704CFF : 0x20FFFFFF, 6);
        g.drawCenteredTextWithShadow(textRenderer, Fonts.of(c.fog ? "Туман: ВКЛ" : "Туман: ВЫКЛ"), x + 39, top + 15, 0xFFFFFF);

        for (int i = 0; i < 90; i++)
            g.fillGradient(x + i, y, x + i + 1, y + 90, 0xFF000000 | MathHelper.hsvToRgb(hue, i / 89f, 1f), 0xFF000000);
        for (int i = 0; i < 90; i++)
            g.fill(x + 96, y + i, x + 108, y + i + 1, 0xFF000000 | MathHelper.hsvToRgb(i / 90f, 1f, 1f));
        ring(g, x + Math.round(sat * 89), y + Math.round((1 - val) * 89));
        g.fill(x + 94, y + (int) (hue * 89), x + 110, y + (int) (hue * 89) + 2, 0xFFFFFFFF);

        g.fill(x, top + 118, x + 90, top + 138, 0xFF000000 | c.fogColor);
        hex.render(g, mx, my, delta);
        for (int i = 0; i < PRESETS.length; i++)
            g.fill(x + i * 20, top + 144, x + i * 20 + 16, top + 156, 0xFF000000 | PRESETS[i]);

        slider(g, "Начало", c.fogStart, x, top + 166);
        slider(g, "Конец", c.fogEnd, x, top + 190);

        // preview: rows of posts fading into the chosen colour
        int px = left + 294, py = top + 12;
        glass(g, px, py, 96, 196, 0x18FFFFFF, 8);
        g.fill(px + 4, py + 4, px + 92, py + 110, 0xFF000000 | (c.fog ? c.fogColor : 0x7AA8FF));
        g.fill(px + 4, py + 110, px + 92, py + 192, 0xFF2F5A22);
        for (int k = 5; k >= 0; k--) {
            float distance = 8 + k * 30;
            float f = c.fog ? MathHelper.clamp((distance - c.fogStart) / Math.max(1f, c.fogEnd - c.fogStart), 0f, 1f) : 0f;
            int h = 70 - k * 10, base = py + 180 - k * 14;
            int alpha = (int) (f * 255) << 24;
            for (int sx : new int[]{px + 8 + k * 6, px + 80 - k * 6}) {
                g.fill(sx, base - h, sx + 8, base, 0xFF3B2A18);
                g.fill(sx, base - h, sx + 8, base, alpha | c.fogColor);
            }
            g.fill(px + 4, base - 6, px + 92, base, (int) (f * 160) << 24 | c.fogColor);
        }
    }

    private void slider(DrawContext g, String label, float value, int x, int y) {
        g.drawTextWithShadow(textRenderer, Fonts.of(label + ": " + Math.round(value) + (label.endsWith("%") ? "" : " бл.")), x, y, 0xFFFFFF);
        g.fill(x, y + 12, x + 160, y + 15, 0x60FFFFFF);
        int knob = x + Math.round(value / 256f * 156);
        g.fill(knob, y + 9, knob + 5, y + 18, 0xFFFFFFFF);
    }

    private static void ring(DrawContext g, int x, int y) {
        g.fill(x - 3, y - 3, x + 4, y - 2, -1);
        g.fill(x - 3, y + 3, x + 4, y + 4, -1);
        g.fill(x - 3, y - 2, x - 2, y + 3, -1);
        g.fill(x + 3, y - 2, x + 4, y + 3, -1);
    }

    private void applyDrag(double mx, double my) {
        ModConfig c = ModConfig.get();
        float along = MathHelper.clamp((float) (mx - left - 94) / 160f, 0f, 1f);
        if (drag >= 5) {
            float amount = MathHelper.clamp(along * 2.56f, 0.5f, 2f);
            if (drag == 5) c.espSpeed = amount;
            else if (drag == 6) c.espRadius = amount;
            else if (drag == 7) c.snowDepth = amount;
            else c.snowRange = amount;
        } else if (drag == 1) {
            sat = MathHelper.clamp((float) (mx - left - 94) / 89f, 0f, 1f);
            val = 1f - MathHelper.clamp((float) (my - top - 34) / 89f, 0f, 1f);
        } else if (drag == 2) {
            hue = MathHelper.clamp((float) (my - top - 34) / 90f, 0f, 0.999f);
        } else if (drag == 3) {
            c.fogStart = Math.min(along * 256, c.fogEnd - 1);
        } else if (drag == 4) {
            c.fogEnd = Math.max(along * 256, c.fogStart + 1);
        }
        if (drag == 1 || drag == 2) {
            float h = hue, s = sat, v = val;
            hex.setText(String.format("%06X", MathHelper.hsvToRgb(h, s, v) & 0xFFFFFF));
            hue = h; sat = s; val = v; // keep the exact cursor position, even for black and grey
        }
    }

    // ---------- target tabs ----------

    private void targetTab(DrawContext g) {
        ModConfig c = ModConfig.get();
        int x = left + 94;
        if (tab == 5 || tab == 6) {
            if (tab == 5) {
                toggle(g, "Кольцо", c.espOn, x, top + 12);
                slider(g, "Скорость %", c.espSpeed * 100, x, top + 90);
                slider(g, "Радиус %", c.espRadius * 100, x, top + 120);
            } else {
                toggle(g, "Карточка цели", c.hudOn, x, top + 12);
                g.drawTextWithShadow(textRenderer, Fonts.of("Открой чат, чтобы двигать"), x, top + 92, 0xB8B8C0);
            }
            g.drawTextWithShadow(textRenderer, Fonts.of("Цвет"), x, top + 44, 0xFFFFFF);
            for (int i = 0; i < RenderUtils.COLORS.length; i++) {
                RenderUtils.rounded(g, x + i * 30, top + 58, 24, 18, 5, 0xFF000000 | RenderUtils.COLORS[i]);
                if (i == c.accent) g.fill(x + i * 30, top + 79, x + i * 30 + 24, top + 81, -1);
            }
        } else if (tab == 7) {
            toggle(g, "Ватермарка", c.watermark, x, top + 12);
            toggle(g, "FPS и пинг", c.infoHud, x, top + 36);
            toggle(g, "Координаты", c.coordsHud, x, top + 60);
            g.drawTextWithShadow(textRenderer, Fonts.of("Открой чат, чтобы двигать"), x, top + 92, 0xB8B8C0);
        } else {
            toggle(g, "Объёмный снег", c.deepSnow, x, top + 12);
            toggle(g, "Снегопад", c.worldSnow, x, top + 36);
            slider(g, "Высота %", c.snowDepth * 100, x, top + 70);
            slider(g, "Дальность %", c.snowRange * 100, x, top + 100);
        }
    }

    private void toggle(DrawContext g, String name, boolean on, int x, int y) {
        glass(g, x, y, 160, 20, on ? 0x80704CFF : 0x20FFFFFF, 6);
        g.drawCenteredTextWithShadow(textRenderer, Fonts.of(name + (on ? ": ВКЛ" : ": ВЫКЛ")), x + 80, y + 6, 0xFFFFFF);
    }

    private boolean targetClick(double mx, double my) {
        ModConfig c = ModConfig.get();
        int x = left + 94;
        boolean first = inside(mx, my, x, top + 12, 160, 20);
        boolean second = inside(mx, my, x, top + 36, 160, 20);
        if (tab == 5 || tab == 6) {
            for (int i = 0; i < RenderUtils.COLORS.length; i++)
                if (inside(mx, my, x + i * 30, top + 58, 24, 18)) c.accent = i;
            if (first && tab == 5) c.espOn ^= true;
            if (first && tab == 6) c.hudOn ^= true;
            drag = tab != 5 ? 0 : inside(mx, my, x, top + 98, 162, 12) ? 5 : inside(mx, my, x, top + 128, 162, 12) ? 6 : 0;
        } else if (tab == 7) {
            if (first) c.watermark ^= true;
            if (second) c.infoHud ^= true;
            if (inside(mx, my, x, top + 60, 160, 20)) c.coordsHud ^= true;
        } else {
            if (first) c.deepSnow ^= true;
            if (second) c.worldSnow ^= true;
            drag = inside(mx, my, x, top + 78, 162, 12) ? 7 : inside(mx, my, x, top + 108, 162, 12) ? 8 : 0;
        }
        if (drag != 0) applyDrag(mx, my);
        ModConfig.save();
        return true;
    }

    // ---------- input ----------

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < TABS.length; i++)
            if (inside(mx, my, left + 6, top + 28 + i * 16, 78, 15)) {
                if (i == TABS.length - 1) client.setScreen(new CustomizerScreen(this));
                else { tab = i; clearAndInit(); }
                return true;
            }
        if (tab == 11 && inside(mx, my, left + 94, top + 150, 160, 20) && client.player != null) {
            DeathEffects.play(client.player, true);
            client.setScreen(null);
            return true;
        }
        if (tab > 4 && tab < 9 && targetClick(mx, my)) return true;
        for (int cat : categories())
            for (int i = 0; i < ITEMS[cat].length; i++) {
                int[] r = cell(cat, i);
                if (inside(mx, my, r[0], r[1], r[2], r[3])) {
                    select(cat, i);
                    return true;
                }
            }
        if (tab == 4) {
            int x = left + 94;
            if (inside(mx, my, x, top + 10, 78, 18)) ModConfig.get().fog ^= true;
            for (int i = 0; i < PRESETS.length; i++)
                if (inside(mx, my, x + i * 20, top + 144, 16, 12)) hex.setText(String.format("%06X", PRESETS[i]));
            drag = inside(mx, my, x, top + 34, 90, 90) ? 1 : inside(mx, my, x + 94, top + 34, 16, 90) ? 2
                    : inside(mx, my, x, top + 174, 162, 12) ? 3 : inside(mx, my, x, top + 198, 162, 12) ? 4 : 0;
            if (drag != 0) applyDrag(mx, my);
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (drag != 0 && tab >= 4) {
            applyDrag(mx, my);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        drag = 0;
        return super.mouseReleased(mx, my, button);
    }

    // ---------- icons and 3D ----------

    private void icon(DrawContext g, int t, int i, int cx, int cy) {
        if (t == 6) {
            for (int k = 0; k < 8; k++) {
                int h = 8 + (int) (7 * Math.abs(Math.sin(Util.getMeasuringTimeMs() / 180.0 + k * 1.7)));
                g.fillGradient(cx - 16 + k * 4, cy + 10 - h, cx - 12 + k * 4, cy + 10,
                        0x20000000 | FireStyle.COLORS[i][0], 0xFF000000 | FireStyle.COLORS[i][1]);
            }
        } else if (t == 7) {
            g.drawCenteredTextWithShadow(textRenderer, Fonts.of("Аа Bb", i), cx, cy - 4, 0xFFFFFF);
        } else if (t == 5) {
            if (i == 0) g.fill(cx - 22, cy - 16, cx + 22, cy + 16, 0xFF7AA8FF);
            else g.fillGradient(cx - 22, cy - 16, cx + 22, cy + 16,
                    0xFF000000 | VoidSkyRenderer.COLORS[i][0], 0xFF000000 | VoidSkyRenderer.COLORS[i][1]);
            if (i == 5 || i == 7) g.fill(cx + 5, cy - 13, cx + 15, cy - 3, i == 5 ? 0xFFD0182C : 0xFFF2F6FF);
            if (i == 3) g.fillGradient(cx - 22, cy - 8, cx + 22, cy + 8, 0x0030FFA0, 0xA030FFA0);
            if (i == 2 || i == 3 || i >= 5)
                for (int s = 0; s < 14; s++)
                    g.fill(cx - 20 + s * 17 % 40, cy - 14 + s * 11 % 28, cx - 19 + s * 17 % 40, cy - 13 + s * 11 % 28, -1);
        } else if (i == 0) {
            g.drawCenteredTextWithShadow(textRenderer, "∅", cx, cy - 4, 0x666666);
        } else if (t == 0) {
            spin(g, cx, cy, 2.1f, 8f, consumers -> CosmeticFeature.boxes(
                    consumers.getBuffer(RenderLayer.getDebugQuads()), shifted(g), Catalog.swordBoxes(i, false)));
        } else if (t == 1) {
            int[][] parts = {{-4, 0, 8, 8, 8, 8}, {-4, 8, 20, 20, 8, 12}, {-8, 8, 44, 20, 4, 12},
                    {4, 8, 36, 52, 4, 12}, {-4, 20, 4, 20, 4, 12}, {0, 20, 20, 52, 4, 12}};
            for (int[] p : parts)
                g.drawTexture(RenderLayer::getGuiTextured, Catalog.skin(i), cx + p[0], cy - 16 + p[1],
                        p[2], p[3], p[4], p[5], p[4], p[5], 64, 64);
        } else {
            float scale = t == 2 ? 1f : 2.2f;
            float centre = t == 2 ? 2f : t == 3 ? -11f : -15f;
            spin(g, cx, cy, scale, centre, consumers -> {
                var buffer = consumers.getBuffer(RenderLayer.getDebugQuads());
                if (t == 2) CosmeticFeature.wings(buffer, g.getMatrices(), i);
                else if (t == 3) CosmeticFeature.boxes(buffer, g.getMatrices(), Catalog.hat(i));
                else CosmeticFeature.halo(buffer, g.getMatrices(), i);
            });
        }
    }

    /** Sword boxes start at x 0, so move their middle onto the spin axis. */
    private static net.minecraft.client.util.math.MatrixStack shifted(DrawContext g) {
        g.getMatrices().translate(-0.5f, 0f, -0.5f);
        return g.getMatrices();
    }

    private void mannequin(DrawContext g, int cx, int cy) {
        ModConfig c = ModConfig.get();
        List<float[]> body = List.of(new float[]{-4, -8, -4, 8, 8, 8, 0x3A3A44}, new float[]{-4, 0, -2, 8, 12, 4, 0x22222A},
                new float[]{-8, 0, -2, 4, 12, 4, 0x2C2C36}, new float[]{4, 0, -2, 4, 12, 4, 0x2C2C36},
                new float[]{-4, 12, -2, 4, 12, 4, 0x18181E}, new float[]{0, 12, -2, 4, 12, 4, 0x1E1E26});
        spin(g, cx, cy, 3.1f, 5f, consumers -> {
            var buffer = consumers.getBuffer(RenderLayer.getDebugQuads());
            CosmeticFeature.boxes(buffer, g.getMatrices(), body);
            CosmeticFeature.wings(buffer, g.getMatrices(), c.wings);
            CosmeticFeature.boxes(buffer, g.getMatrices(), Catalog.hat(c.hat));
            CosmeticFeature.halo(buffer, g.getMatrices(), c.halo);
        });
    }

    private static void spin(DrawContext g, int cx, int cy, float scale, float centre,
                             Consumer<VertexConsumerProvider> draw) {
        var m = g.getMatrices();
        m.push();
        m.translate(cx, cy, 150f);
        m.scale(scale * 16f, scale * 16f, scale * 16f);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-12f));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(Util.getMeasuringTimeMs() / 25f % 360f));
        m.translate(0f, -centre / 16f, 0f);
        g.draw(draw);
        m.pop();
    }

    private static void glass(DrawContext g, int x, int y, int w, int h, int fill, int r) {
        for (int row = 0; row < h; row++) {
            int d = Math.min(row, h - 1 - row);
            int in = d >= r ? 0 : r - (int) Math.sqrt(r * r - (r - d) * (r - d));
            int rim = row == 0 ? 0x90FFFFFF : 0x38FFFFFF;
            if (row == 0 || row == h - 1) {
                g.fill(x + in, y + row, x + w - in, y + row + 1, rim);
            } else {
                g.fill(x + in, y + row, x + in + 1, y + row + 1, rim);
                g.fill(x + in + 1, y + row, x + w - in - 1, y + row + 1, fill);
                g.fill(x + w - in - 1, y + row, x + w - in, y + row + 1, rim);
            }
        }
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override public void removed() { ModConfig.save(); }
    @Override public void close() { client.setScreen(parent); }
}
