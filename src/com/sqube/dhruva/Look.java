package com.sqube.dhruva;

import android.content.Context;
import android.graphics.Typeface;
import android.util.SparseArray;

/** The colours of the three looks, and the font. */
final class Look {
    static final Look NIGHT = new Look("Night", false, 0xFF000000, 0xFFFFFFFF, 0xFFA6A6AD, 0xFF151517, 0xFF1B1B1E, 0xFF35D0BA, 0xFF00201C, 0xFFFFC531, 0xFFFF8A80,
            0xFF1D1E22, 0xFF08080A, 0xFF4A4B52, 0xFF17181B, 0xFF6C6C74, 0xFFB9B9BF, 0xFFFFFFFF, 0xFFFF4B3E, 0xFF35D0BA, 0xFF303138, 0xFF1C1D21);
    static final Look DAY = new Look("Day", true, 0xFFF1F2F5, 0xFF15181D, 0xFF565B65, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF00796B, 0xFFFFFFFF, 0xFF8A5200, 0xFFB3261E,
            0xFFFFFFFF, 0xFFEBEDF1, 0xFFFFFFFF, 0xFFC3C7CF, 0xFFA3A8B1, 0xFF5B606A, 0xFF15181D, 0xFFD92B1F, 0xFF00796B, 0xFFDCDFE5, 0xFFC6CAD2);
    static final Look BRASS = new Look("Brass", false, 0xFF150F08, 0xFFF8EAD0, 0xFFC5AF86, 0xFF241B10, 0xFF2A2013, 0xFFE8B44A, 0xFF1E1403, 0xFFFFC531, 0xFFFF9C82,
            0xFFF6E8C6, 0xFFD9B878, 0xFFFFE3A0, 0xFF6E4B1A, 0xFF8A6B3A, 0xFF553A15, 0xFF2A1A08, 0xFFB3261E, 0xFF0B6B5D, 0xFFC79C54, 0xFFA87C38);
    static final Look[] ALL = {NIGHT, DAY, BRASS};

    /** The look in use. */
    static Look now = NIGHT;

    final String name;
    final boolean light;
    /** Page: background, text, quiet text, cards, sheets, highlight and the text on it, warning, off course. */
    final int back, text, soft, card, sheet, accent, onAccent, warn, off;
    /** Dial: middle and edge of the plate, bright and dark metal, three kinds of marks, north, marks of the user, two sides of the star. */
    final int plate, edge, shine, metal, small, middle, large, north, mark, starLight, starDark;

    private Look(String name, boolean light, int... c) {
        this.name = name;
        this.light = light;
        back = c[0]; text = c[1]; soft = c[2]; card = c[3]; sheet = c[4]; accent = c[5]; onAccent = c[6]; warn = c[7]; off = c[8];
        plate = c[9]; edge = c[10]; shine = c[11]; metal = c[12]; small = c[13]; middle = c[14]; large = c[15];
        north = c[16]; mark = c[17]; starLight = c[18]; starDark = c[19];
    }

    private static final SparseArray<Typeface> FONTS = new SparseArray<>();

    /** The app's own font, so that it looks the same on every phone. */
    static Typeface font(Context c, int weight) {
        Typeface t = FONTS.get(weight);
        if (t == null) FONTS.put(weight, t = new Typeface.Builder(c.getAssets(), "outfit.ttf").setFontVariationSettings("'wght' " + weight).build());
        return t;
    }
}
