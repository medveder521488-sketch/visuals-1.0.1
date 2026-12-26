package dev.visualcustomizer;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Font of the mod's own menu and HUD. */
public final class Fonts {
    public static final String[] NAMES = {"Майнкрафт", "Montserrat", "Comfortaa", "Russo One"};
    private static final String[] IDS = {null, "montserrat", "comfortaa", "russo"};

    public static MutableText of(String s, int font) {
        MutableText text = Text.literal(s);
        return font <= 0 || font >= IDS.length ? text
                : text.setStyle(Style.EMPTY.withFont(Identifier.of(VisualCustomizerClient.ID, IDS[font])));
    }

    public static MutableText of(String s) { return of(s, ModConfig.get().font); }

    public static MutableText fit(TextRenderer renderer, String s, int width) {
        while (s.length() > 1 && renderer.getWidth(of(s)) > width) s = s.substring(0, s.length() - 1);
        return of(s);
    }
}
