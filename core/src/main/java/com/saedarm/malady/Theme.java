package com.saedarm.malady;

import com.badlogic.gdx.graphics.Color;

/** Palette #35 Amethyst Gold + type scale. No colour literals for UI anywhere else. */
public final class Theme {
    private Theme() {}
    public static final Color BG = Color.valueOf("10002Bff");
    public static final Color SURFACE = Color.valueOf("240046ff");
    public static final Color PRIMARY = Color.valueOf("9D4EDDff");
    public static final Color SECONDARY = Color.valueOf("5A189Aff");
    public static final Color ACCENT = Color.valueOf("FFD166ff");
    public static final Color TEXT = Color.valueOf("F5EBFFff");
    public static final Color MUTED = Color.valueOf("C7A6F0ff");
    public static final Color DANGER = Color.valueOf("FF5C8Aff");
    public static final Color SUCCESS = Color.valueOf("6EE7B7ff");
    public static final Color ON_PRIMARY = Color.valueOf("10002Bff");
    public static final Color ICE = Color.valueOf("D8F3FFff");
    // pad-style key glyph colours (A green, B red, X blue, Y yellow)
    public static final Color KEY_A = Color.valueOf("6BCB5Bff"), KEY_B = Color.valueOf("E8574Fff"),
            KEY_X = Color.valueOf("4C8DF2ff"), KEY_Y = Color.valueOf("F2C94Cff");

    /** Speech colours per speaker (Content speaker ids). */
    public static final Color[] SPEAKER = {
        Color.valueOf("F5EBFFff"), // Barnaby
        Color.valueOf("6EE7B7ff"), // Gordon
        Color.valueOf("FF8FB1ff"), // MOTHER
        Color.valueOf("8FD3FFff"), // Vend-O-Matic
        Color.valueOf("FFB86Bff"), // Old Salt
        Color.valueOf("E0A3FFff"), // Dolores
        Color.valueOf("B8F28Bff"), // Zib
        Color.valueOf("D8F3FFff"), // Harbormaster
        Color.valueOf("FFD166ff"), // Narrator
        Color.valueOf("C9B8A6ff"), // Crew
    };
    /** Talk-blip pitch per speaker. */
    public static final float[] VOICE = {1.0f, 1.45f, 1.7f, 0.75f, 0.6f, 1.25f, 1.9f, 0.85f, 1.1f, 0.7f};

    // type scale (px at 1080p)
    public static final int LOGO = 136, LOGO_SMALL = 56, H1 = 96, H2 = 64, BUTTON = 32, BUTTON_HERO = 36, BODY = 26, CAPTION = 22, SPEECH = 34;
    public static final float RADIUS = 12;
    public static final float SAFE_X = 96, SAFE_Y = 64;
}
