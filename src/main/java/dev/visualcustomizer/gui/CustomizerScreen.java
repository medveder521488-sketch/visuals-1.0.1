package dev.visualcustomizer.gui;

import dev.visualcustomizer.ModConfig;
import dev.visualcustomizer.PackTextureManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class CustomizerScreen extends Screen {
    private static final String[] TABS = {"Textures", "Viewmodel", "Sky & Loading", "Winter & Snow"};
    private static final int[] COLORS = {0x101828, 0x000000, 0x0B3D6E, 0x2B1B3D, 0xEF323D};
    private static int tab = 0;
    private static boolean editTotem = false;
    private final Screen parent;
    private int slot;

    public CustomizerScreen(Screen parent) {
        super(Text.literal("VisualCustomizer"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ModConfig c = ModConfig.get();
        slot = 0;
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            ButtonWidget b = ButtonWidget.builder(Text.literal(TABS[i]), x -> { tab = index; clearAndInit(); })
                    .dimensions(width / 2 - 204 + i * 102, 24, 100, 20).build();
            b.active = tab != i;
            addDrawableChild(b);
        }
        switch (tab) {
            case 0 -> textures(c);
            case 1 -> viewmodel(c);
            case 2 -> skyAndLoading(c);
            default -> winter(c);
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> close())
                .dimensions(width / 2 - 75, height - 26, 150, 20).build());
    }

    private void textures(ModConfig c) {
        for (String s : PackTextureManager.SLOTS) {
            String name = s.substring(s.indexOf('/') + 1).replace('_', ' ');
            List<String> choices = PackTextureManager.choices(s);
            button(() -> name + ": " + label(c.textures.getOrDefault(s, ""), "default"), () -> {
                c.textures.put(s, next(choices, c.textures.getOrDefault(s, "")));
                PackTextureManager.apply(s);
            });
        }
        button(() -> "Rescan packs", () -> {
            PackTextureManager.scan();
            PackTextureManager.applyAll();
            clearAndInit();
        });
    }

    private void viewmodel(ModConfig c) {
        ModConfig.Viewmodel v = editTotem ? c.totem : c.sword;
        button(() -> "Editing: " + (editTotem ? "Totem" : "Swords"), () -> { editTotem = !editTotem; clearAndInit(); });
        button(() -> "Reset this item", () -> {
            if (editTotem) c.totem = new ModConfig.Viewmodel(); else c.sword = new ModConfig.Viewmodel();
            clearAndInit();
        });
        slider("Offset X", -1, 1, v.x, n -> v.x = n);
        slider("Offset Y", -1, 1, v.y, n -> v.y = n);
        slider("Offset Z", -1, 1, v.z, n -> v.z = n);
        slider("Scale", 0.1f, 2, v.scale, n -> v.scale = n);
        slider("Pitch", -180, 180, v.pitch, n -> v.pitch = n);
        slider("Yaw", -180, 180, v.yaw, n -> v.yaw = n);
        slider("Roll", -180, 180, v.roll, n -> v.roll = n);
        button(() -> "Totem pop: " + onOff(c.totemPop), () -> c.totemPop = !c.totemPop);
        slider("Totem pop scale", 0.1f, 2, c.totemPopScale, n -> c.totemPopScale = n);
    }

    private void skyAndLoading(ModConfig c) {
        button(() -> "Custom loading: " + onOff(c.customLoading), () -> c.customLoading = !c.customLoading);
        List<String> logos = PackTextureManager.logoChoices();
        button(() -> "Logo: " + label(c.logoPack, "config PNG"), () -> {
            c.logoPack = next(logos, c.logoPack);
            PackTextureManager.reloadLogo();
        });
        button(() -> String.format("Background: #%06X", c.loadingColor), () -> {
            int i = 0;
            while (i < COLORS.length && COLORS[i] != c.loadingColor) i++;
            c.loadingColor = COLORS[(i + 1) % COLORS.length];
        });
        slider("Logo width", 64, 400, c.logoWidth, n -> c.logoWidth = Math.round(n));
        button(() -> "Sky tint: " + onOff(c.skyTint), () -> c.skyTint = !c.skyTint);
        slider("Sky red", 0, 255, c.skyR, n -> c.skyR = Math.round(n));
        slider("Sky green", 0, 255, c.skyG, n -> c.skyG = Math.round(n));
        slider("Sky blue", 0, 255, c.skyB, n -> c.skyB = Math.round(n));
    }

    private void winter(ModConfig c) {
        button(() -> "Menu snow: " + onOff(c.menuSnow), () -> c.menuSnow = !c.menuSnow);
        slider("Flake count", 20, 600, c.flakeCount, n -> c.flakeCount = Math.round(n));
        slider("Fall speed", 0.2f, 4, c.fallSpeed, n -> c.fallSpeed = n);
        button(() -> "World snow: " + onOff(c.worldSnow), () -> c.worldSnow = !c.worldSnow);
        slider("World flakes", 200, 4000, c.worldFlakes, n -> c.worldFlakes = Math.round(n));
        slider("Flake size", 0.06f, 0.35f, c.flakeSize, n -> c.flakeSize = n);
        button(() -> "Frosty grass/leaves: " + onOff(c.snowyColors), () -> {
            c.snowyColors = !c.snowyColors;
            if (client.world != null) client.worldRenderer.reload();
        });
        button(() -> "Snowy grass blocks: " + onOff(c.snowyBlocks), () -> {
            c.snowyBlocks = !c.snowyBlocks;
            PackTextureManager.applySnowyBlocks();
        });
    }

    // Two-column layout, filled left to right.
    private <T extends ClickableWidget> void place(T widget) {
        widget.setPosition(width / 2 - 154 + (slot % 2) * 158, 50 + (slot / 2) * 22);
        slot++;
        addDrawableChild(widget);
    }

    private void button(Supplier<String> text, Runnable action) {
        place(ButtonWidget.builder(Text.literal(text.get()), b -> {
            action.run();
            b.setMessage(Text.literal(text.get()));
        }).dimensions(0, 0, 150, 20).build());
    }

    private void slider(String name, float min, float max, float current, Consumer<Float> setter) {
        place(new SliderWidget(0, 0, 150, 20, Text.empty(), (current - min) / (max - min)) {
            { updateMessage(); }
            private float real() { return min + (float) value * (max - min); }
            @Override protected void updateMessage() {
                setMessage(Text.literal(name + ": " + String.format(max > 10 ? "%.0f" : "%.2f", real())));
            }
            @Override protected void applyValue() { setter.accept(real()); }
        });
    }

    private static String onOff(boolean b) { return b ? "ON" : "OFF"; }
    private static String label(String value, String fallback) {
        if (value.isEmpty()) return fallback;
        return value.length() > 14 ? value.substring(0, 13) + "…" : value;
    }
    private static String next(List<String> list, String current) {
        return list.get((list.indexOf(current) + 1) % list.size());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 9, 0xFFFFFF);
    }

    @Override public void removed() { ModConfig.save(); }
    @Override public void close() { client.setScreen(parent); }
}
