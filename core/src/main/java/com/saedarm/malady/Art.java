package com.saedarm.malady;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;

/**
 * Placeholder art, drawn in code with flat cartoon shapes and dark outlines.
 * Every scene is 1920x1080 and lines up with the hotspot rects in Content.
 * To use painted art later: draw a background Texture per scene here instead, keep the hotspots.
 */
public final class Art {
    static final Color OUT = Color.valueOf("10002Bff");
    static final Color SKY_TOP = Color.valueOf("1A0640ff"), SKY_BOT = Color.valueOf("10002Bff");
    static final Color NEB1 = Color.valueOf("9D4EDDff"), NEB2 = Color.valueOf("6EE7B7ff");
    static final Color ICE = Color.valueOf("D8F3FFff"), ICE_D = Color.valueOf("6C8FC9ff");
    static final Color GROUND = Color.valueOf("3B2A7Aff"), GROUND_D = Color.valueOf("1E0F4Aff");
    static final Color WOOD = Color.valueOf("7A3E1Dff"), WOOD_L = Color.valueOf("A0582Cff"), WOOD_D = Color.valueOf("4E2410ff");
    static final Color GOLD = Color.valueOf("FFD166ff"), PLANET = Color.valueOf("E0903Aff"), PLANET_D = Color.valueOf("6B2A2Aff");
    static final Color SKIN = Color.valueOf("F3C7A0ff"), COAT = Color.valueOf("9D4EDDff"), COAT_D = Color.valueOf("5A189Aff");
    static final Color HAT = Color.valueOf("1B0B33ff"), PANTS = Color.valueOf("3B2A7Aff"), WHITE = Color.valueOf("F5EBFFff");
    static final Color METAL = Color.valueOf("5C5A7Aff"), METAL_L = Color.valueOf("8C88B0ff"), METAL_D = Color.valueOf("34324Aff");
    static final Color GREEN = Color.valueOf("6EE7B7ff"), PINK = Color.valueOf("FF5C8Aff"), ALIEN = Color.valueOf("8FD36Bff");
    static final Color SCURVY = Color.valueOf("A8C27Aff"), RED = Color.valueOf("E8574Fff"), BEARD = Color.valueOf("E8E4F0ff");

    final Ui ui; final ShapeRenderer sr;
    final float[] starX = new float[90], starY = new float[90], starR = new float[90], starP = new float[90];
    float t;
    public boolean menu;

    public Art(Ui ui) {
        this.ui = ui; this.sr = ui.sr;
        MathUtils.random.setSeed(42);
        for (int i = 0; i < starX.length; i++) {
            starX[i] = MathUtils.random(0f, 1920f); starY[i] = MathUtils.random(380f, 1080f);
            starR[i] = MathUtils.random(1f, 2.8f); starP[i] = MathUtils.random(0f, 6.28f);
        }
    }

    // ================= helpers =================

    void col(Color c) { sr.setColor(c); }
    void col(Color c, float a) { sr.setColor(c.r, c.g, c.b, c.a * a); }
    void vgrad(float x, float y, float w, float h, Color bottom, Color top) { ui.shapes(); sr.rect(x, y, w, h, bottom, bottom, top, top); }
    void box(float x, float y, float w, float h, Color fill) { ui.shapes(); col(OUT); sr.rect(x - 4, y - 4, w + 8, h + 8); col(fill); sr.rect(x, y, w, h); }
    void rbox(float x, float y, float w, float h, float r, Color fill) { ui.round(x - 4, y - 4, w + 8, h + 8, r + 4, OUT, 1); ui.round(x, y, w, h, r, fill, 1); }
    void circ(float x, float y, float r, Color fill) { ui.shapes(); col(OUT); sr.circle(x, y, r + 4, 28); col(fill); sr.circle(x, y, r, 28); }
    void dot(float x, float y, float r, Color c) { ui.shapes(); col(c); sr.circle(x, y, r, 18); }
    void tri(float x1, float y1, float x2, float y2, float x3, float y3, Color c) { ui.shapes(); col(c); sr.triangle(x1, y1, x2, y2, x3, y3); }
    void line(float x1, float y1, float x2, float y2, float w, Color c) { ui.shapes(); col(c); sr.rectLine(x1, y1, x2, y2, w); }
    void ell(float x, float y, float w, float h, Color c) { ui.shapes(); col(c); sr.ellipse(x - w / 2, y - h / 2, w, h, 28); }

    void glow(float x, float y, float r, Color c, float a) {
        ui.shapes();
        for (int i = 28; i >= 1; i--) { float f = i / 28f; col(c, a * 0.016f); sr.circle(x, y, r * f * f, 56); }
    }

    void sky(float drift) {
        vgrad(0, 0, 1920, 1080, SKY_BOT, SKY_TOP);
        glow(1300 + drift * 20, 640, 820, NEB1, 1.0f);
        glow(1750 - drift * 10, 900, 380, NEB2, 0.6f);
        for (int i = 0; i < starX.length; i++) {
            float tw = 0.55f + 0.45f * MathUtils.sin(t * 1.7f + starP[i]);
            dot((starX[i] + drift * 6) % 1920, starY[i], starR[i], c(WHITE, tw));
        }
    }

    final Color tmp = new Color();
    Color c(Color base, float a) { return tmp.set(base.r, base.g, base.b, base.a * a); }

    void planet(float x, float y, float r) {
        ui.shapes();
        col(GOLD, 0.35f); ellRing(x, y, r * 1.9f, r * 0.35f, -14, 14);
        circ(x, y, r, PLANET);
        dot(x - r * 0.3f, y + r * 0.25f, r * 0.11f, c(PLANET_D, 0.5f));
        dot(x + r * 0.3f, y - r * 0.2f, r * 0.17f, c(PLANET_D, 0.4f));
        dot(x - r * 0.35f, y + r * 0.45f, r * 0.25f, c(GOLD, 0.35f));
    }

    void ellRing(float x, float y, float rx, float ry, float rot, float w) {
        float cs = MathUtils.cosDeg(rot), sn = MathUtils.sinDeg(rot);
        float px = 0, py = 0;
        for (int i = 0; i <= 48; i++) {
            float a = i / 48f * MathUtils.PI2;
            float ex = MathUtils.cos(a) * rx, ey = MathUtils.sin(a) * ry;
            float qx = x + ex * cs - ey * sn, qy = y + ex * sn + ey * cs;
            if (i > 0) sr.rectLine(px, py, qx, qy, w);
            px = qx; py = qy;
        }
    }

    void comet(float x, float y, float s, float rot) {
        ui.shapes();
        col(ICE, 0.18f); sr.rectLine(x, y, x + 260 * s, y - 110 * s, 34 * s);
        float[] pts = {-40, 0, -16, 26, 26, 22, 42, -6, 18, -30, -28, -24};
        float cs = MathUtils.cosDeg(rot), sn = MathUtils.sinDeg(rot);
        for (int pass = 0; pass < 2; pass++) {
            float g = pass == 0 ? 1.15f : 1f;
            col(pass == 0 ? OUT : ICE);
            for (int i = 0; i < 6; i++) {
                int j = (i + 1) % 6;
                float ax = pts[i * 2] * s * g, ay = pts[i * 2 + 1] * s * g, bx = pts[j * 2] * s * g, by = pts[j * 2 + 1] * s * g;
                sr.triangle(x, y, x + ax * cs - ay * sn, y + ax * sn + ay * cs, x + bx * cs - by * sn, y + bx * sn + by * cs);
            }
        }
        dot(x - 10 * s, y + 8 * s, 9 * s, c(WHITE, 0.6f));
    }

    void icyGround(float y0) {
        ui.shapes();
        col(GROUND_D); sr.rect(0, 0, 1920, y0);
        vgrad(0, 0, 1920, y0, GROUND_D, GROUND);
        for (int i = 0; i < 9; i++) { float x = i * 230 + 40; col(ICE, 0.1f); sr.rect(x, y0 - 60 - (i % 3) * 30, 140, 6); }
        col(ICE, 0.35f); sr.rect(0, y0 - 3, 1920, 6);
    }

    // ================= scenes =================

    public void scene(Adventure a, String id, float time, int talking) {
        t = time;
        float drift = MathUtils.sin(time * 0.15f) * 2;
        switch (id) {
            case "ship": ship(a, talking); break;
            case "dock": dock(a, drift, talking); break;
            case "market": market(a, drift, talking); break;
            case "cantina": cantina(a, talking); break;
            default: sky(drift);
        }
    }

    void ship(Adventure a, int talking) {
        // cabin walls
        vgrad(0, 0, 1920, 1080, Color.valueOf("2B1450ff"), Color.valueOf("3B1F66ff"));
        ui.shapes();
        for (int i = 0; i < 12; i++) { col(WOOD_D, 0.35f); sr.rect(i * 170, 360, 6, 720); }
        col(WOOD_D); sr.rect(0, 340, 1920, 26);
        // porthole showing space
        circ(1500, 760, 120, SKY_TOP); glow(1530, 760, 110, NEB1, 1f);
        for (int i = 0; i < 8; i++) dot(1430 + i * 21, 720 + (i * 37 % 90), 2, WHITE);
        comet(1460 + MathUtils.sin(t * 0.3f) * 10, 790, 0.6f, 10);
        ui.shapes(); col(GOLD); ellRing(1500, 760, 124, 124, 0, 8);
        // floor planks
        vgrad(0, 0, 1920, 360, WOOD_D, WOOD);
        for (int i = 0; i < 7; i++) { col(WOOD_D, 0.6f); sr.rect(0, 40 + i * 48, 1920, 4); }
        // star map console
        rbox(300, 450, 200, 190, 10, METAL);
        rbox(320, 520, 160, 100, 8, SKY_TOP);
        for (int i = 0; i < 5; i++) dot(340 + i * 30, 540 + (i * 23 % 60), 5 + (i % 2) * 3, i == 2 ? GOLD : NEB2);
        box(380, 360, 40, 90, METAL_D);
        // couch
        rbox(360, 230, 300, 130, 24, COAT_D);
        rbox(370, 300, 280, 70, 18, COAT);
        rbox(340, 230, 50, 110, 16, COAT); rbox(630, 230, 50, 110, 16, COAT);
        if (!a.is("couch")) dot(470, 300, 10, GOLD);
        // M.O.T.H.E.R.
        rbox(820, 520, 160, 200, 14, METAL_D);
        float blink = (t % 5) < 0.12f ? 0.2f : 1f;
        glow(900, 620, 70, PINK, talking == Content.MOTHER ? 1.6f : 0.8f);
        circ(900, 620, 36, OUT); dot(900, 620, 28 * blink, PINK); dot(900, 620, 12 * blink, OUT);
        line(830, 540, 970, 540, 4, METAL_L);
        // airlock
        rbox(1000, 250, 150, 330, 20, METAL);
        box(1020, 300, 110, 230, METAL_D);
        dot(1075, 415, 34, METAL_L); line(1050, 415, 1100, 415, 8, METAL_D);
        box(1015, 560, 120, 40, Color.valueOf("FFE48Fff"));
        ui.text(ui.captionBold, "NOT A WINDOW", 1015, 592, OUT, 1, com.badlogic.gdx.utils.Align.center, 120, false);
        // crew bunks
        rbox(1500, 230, 300, 210, 10, WOOD);
        box(1520, 320, 260, 12, WOOD_D);
        boolean cured = a.done("cure");
        Color crewSkin = cured ? SKIN : SCURVY;
        for (int i = 0; i < 3; i++) {
            float cx = 1560 + i * 90, cy = i == 1 ? 360 : 260;
            float bob = MathUtils.sin(t * (cured ? 3 : 1) + i) * (cured ? 4 : 2);
            circ(cx, cy + 26 + bob, 26, crewSkin);
            if (!cured) { dot(cx - 8, cy + 30 + bob, 4, OUT); dot(cx + 8, cy + 30 + bob, 4, OUT); line(cx - 8, cy + 14 + bob, cx + 8, cy + 18 + bob, 3, OUT); }
            else { dot(cx - 8, cy + 32 + bob, 4, OUT); dot(cx + 8, cy + 32 + bob, 4, OUT); ellArc(cx, cy + 20 + bob, 10); }
            rbox(cx - 38, cy - 10, 76, 34, 10, i == 0 ? RED : i == 1 ? NEB2 : GOLD);
        }
        if (talking == Content.CREW) dot(1650, 460, 6, WHITE);
        // Gordon's jar
        gordonJar(1295, 250, 1f, a.is("thawed"), talking == Content.GORDON);
        // gangplank door
        rbox(1720, 230, 160, 300, 16, WOOD_D);
        box(1740, 250, 120, 260, SKY_TOP);
        glow(1800, 380, 90, ICE, 0.5f);
        ui.text(ui.captionBold, "DOCK  ›", 1720, 560, GOLD, 1, com.badlogic.gdx.utils.Align.center, 160, false);
    }

    void ellArc(float cx, float cy, float r) {
        for (int i = 0; i < 6; i++) {
            float a1 = MathUtils.PI + i / 6f * MathUtils.PI, a2 = MathUtils.PI + (i + 1) / 6f * MathUtils.PI;
            line(cx + MathUtils.cos(a1) * r, cy + MathUtils.sin(a1) * r * 0.6f, cx + MathUtils.cos(a2) * r, cy + MathUtils.sin(a2) * r * 0.6f, 3, OUT);
        }
    }

    public void gordonJar(float cx, float y, float s, boolean thawed, boolean talking) {
        float w = 110 * s, h = 150 * s, x = cx - w / 2;
        rbox(x, y, w, h, 18 * s, thawed ? c(GREEN, 0.55f) : c(ICE, 0.75f));
        // head
        float hb = thawed ? MathUtils.sin(t * 2) * 3 * s : 0;
        float hx = cx, hy = y + h * 0.48f + hb;
        circ(hx, hy, 34 * s, thawed ? Color.valueOf("C9A9C9ff") : Color.valueOf("B9C9E6ff"));
        float blink = thawed && (t % 4) < 0.12f ? 0.15f : 1f;
        ui.shapes();
        col(OUT); sr.ellipse(hx - 16 * s, hy + 4 * s, 10 * s, 12 * s * blink, 12); sr.ellipse(hx + 6 * s, hy + 4 * s, 10 * s, 12 * s * blink, 12);
        if (thawed) {
            float mo = talking ? Math.abs(MathUtils.sin(t * 18)) * 10 * s : 2 * s;
            col(OUT); sr.ellipse(hx - 9 * s, hy - 18 * s, 18 * s, 2 * s + mo, 12);
            for (int i = 0; i < 4; i++) dot(x + 20 * s + i * 22 * s, y + 20 * s + ((t * 40 * (i + 1)) % (h - 40 * s)), 4 * s, c(WHITE, 0.5f));
        } else {
            line(hx - 12 * s, hy - 16 * s, hx + 12 * s, hy - 16 * s, 3 * s, OUT);
            for (int i = 0; i < 5; i++) dot(x + 14 * s + i * 20 * s, y + h - 16 * s, 6 * s, c(WHITE, 0.8f));
        }
        box(x + 6 * s, y + h, w - 12 * s, 16 * s, METAL_L);
    }

    void dock(Adventure a, float drift, int talking) {
        sky(drift);
        planet(1480, 800, 120);
        comet(1720 + MathUtils.sin(t * 0.2f) * 14, 620, 1f, 8);
        comet(860, 960, 0.6f, -12);
        icyGround(360);
        // cantina door (left)
        if (!menu) {
        rbox(60, 240, 220, 320, 14, WOOD_D);
        box(90, 260, 160, 230, Color.valueOf("2B1450ff"));
        glow(170, 380, 120, GOLD, 0.6f);
        ui.round(70, 500, 200, 50, 10, PINK, 1);
        ui.text(ui.captionBold, "EVENT HORIZON", 70, 534, OUT, 1, com.badlogic.gdx.utils.Align.center, 200, false);
        }
        // vending machine
        vendMachine(a, talking == Content.VEND);
        // harbormaster
        harbormaster(a, 1245, 250, talking == Content.HARBOR);
        // pirate ship (moored)
        float bob = MathUtils.sin(t * 0.8f) * 6;
        pirateShip(1650, 360 + bob, 0.9f);
        // sign
        line(1590, 360, 1590, 520, 12, WOOD_D);
        rbox(1460, 520, 260, 120, 8, GOLD);
        ui.text(ui.bodyBold, "PORT\nPERIHELION", 1460, 610, OUT, 1, com.badlogic.gdx.utils.Align.center, 260, false);
        // bazaar arrow (right)
        rbox(1800, 230, 110, 70, 8, WOOD);
        ui.text(ui.captionBold, "BAZAAR ›", 1800, 274, GOLD, 1, com.badlogic.gdx.utils.Align.center, 110, false);
    }

    void vendMachine(Adventure a, boolean talking) {
        float x = 640, y = 250;
        rbox(x, y, 170, 330, 10, COAT_D);
        // product window + coin-less "slot" for insults
        box(x + 14, y + 20, 96, 190, c(ICE, 0.35f));
        for (int r = 0; r < 4; r++) for (int k = 0; k < 2; k++) dot(x + 38 + k * 46, y + 46 + r * 44, 12, r % 2 == 0 ? PINK : GOLD);
        box(x + 122, y + 90, 30, 70, GOLD);
        // face screen on top
        box(x + 14, y + 236, 142, 76, SKY_TOP);
        boolean sulk = a.done("vend");
        float eb = (t % 4.3f) < 0.12f ? 2 : 7;
        ui.shapes(); col(NEB2); sr.ellipse(x + 47, y + 280 - eb, 14, eb * 2, 10); sr.ellipse(x + 107, y + 280 - eb, 14, eb * 2, 10);
        if (talking) { ui.shapes(); col(NEB2); float m = 4 + Math.abs(MathUtils.sin(t * 16)) * 12; sr.rect(x + 66, y + 250, 40, m); }
        else if (sulk) { line(x + 64, y + 252, x + 84, y + 262, 4, NEB2); line(x + 84, y + 262, x + 104, y + 252, 4, NEB2); }
        else { line(x + 62, y + 258, x + 110, y + 252, 4, NEB2); line(x + 40, y + 300, x + 60, y + 294, 3, NEB2); line(x + 100, y + 294, x + 120, y + 300, 3, NEB2); }
        ui.text(ui.captionBold, "VEND-O-MATIC", x, y + 330 + 40, GOLD, 1, com.badlogic.gdx.utils.Align.center, 170, false);
    }

    void harbormaster(Adventure a, float cx, float y, boolean talking) {
        boolean thawed = a.done("froze");
        // body
        rbox(cx - 45, y, 90, 120, 18, Color.valueOf("2F4F8Fff"));
        rbox(cx - 50, y + 110, 100, 90, 20, Color.valueOf("3D63B0ff"));
        circ(cx, y + 230, 40, SKIN);
        box(cx - 46, y + 260, 92, 20, OUT); box(cx - 32, y + 276, 64, 22, Color.valueOf("2F4F8Fff"));
        dot(cx - 14, y + 236, 5, OUT); dot(cx + 14, y + 236, 5, OUT);
        if (thawed) { float m = talking ? Math.abs(MathUtils.sin(t * 18)) * 9 : 2; ui.shapes(); col(OUT); sr.ellipse(cx - 10, y + 206, 20, 4 + m, 12); }
        else { dot(cx, y + 210, 9, OUT); } // mid-sneeze
        if (!thawed) {
            ui.round(cx - 70, y - 6, 140, 310, 16, c(ICE, 0.45f), 1);
            ui.shapes();
            col(WHITE, 0.6f);
            for (int i = 0; i < 5; i++) { float a1 = i * 1.3f + 0.4f; sr.rectLine(cx - 50 + i * 22, y + 40 + i * 48, cx - 50 + i * 22 + MathUtils.cos(a1) * 30, y + 40 + i * 48 + MathUtils.sin(a1) * 30, 4); }
        }
    }

    public void pirateShip(float cx, float y, float s) {
        // hull
        ui.shapes();
        float w = 400 * s, h = 110 * s, x = cx - w / 2 + 120 * s;
        col(OUT); sr.triangle(x - 10, y + h + 8, x + 40 * s - 6, y - 8, x + 40 * s, y + h + 8);
        rbox(x + 30 * s, y, w - 60 * s, h, 12, WOOD);
        tri(x, y + h, x + 40 * s, y, x + 40 * s, y + h, WOOD);
        tri(x + w, y + h, x + w - 40 * s, y, x + w - 40 * s, y + h, WOOD);
        line(x + 20 * s, y + h - 24 * s, x + w - 20 * s, y + h - 24 * s, 6 * s, GOLD);
        for (int i = 0; i < 4; i++) circ(x + 90 * s + i * 70 * s, y + 46 * s, 12 * s, OUT);
        // masts and sails
        line(x + 150 * s, y + h, x + 150 * s, y + h + 280 * s, 10 * s, WOOD_D);
        line(x + 280 * s, y + h, x + 280 * s, y + h + 210 * s, 10 * s, WOOD_D);
        sail(x + 158 * s, y + h + 60 * s, 110 * s, 200 * s);
        sail(x + 288 * s, y + h + 50 * s, 80 * s, 150 * s);
        tri(x + 150 * s, y + h + 280 * s, x + 220 * s, y + h + 262 * s, x + 150 * s, y + h + 244 * s, OUT);
        dot(x + 190 * s, y + h + 160 * s, 16 * s, OUT);
        // rocket flames
        float fl = 1 + MathUtils.sin(t * 20) * 0.15f;
        tri(x + 20 * s, y + 40 * s, x - 70 * s * fl, y + 55 * s, x + 20 * s, y + 70 * s, c(PINK, 0.85f));
        tri(x + 20 * s, y + 45 * s, x - 40 * s * fl, y + 55 * s, x + 20 * s, y + 65 * s, GOLD);
        ui.text(ui.captionBold, "MILDLY HAUNTED COMET", x, y + 96 * s, GOLD, 1, com.badlogic.gdx.utils.Align.center, w, false);
    }

    void sail(float x, float y, float w, float h) {
        ui.shapes();
        for (int pass = 0; pass < 2; pass++) {
            float g = pass == 0 ? 5 : 0;
            col(pass == 0 ? OUT : WHITE);
            for (int i = 0; i < 12; i++) {
                float f1 = i / 12f, f2 = (i + 1) / 12f;
                float b1 = MathUtils.sin(f1 * MathUtils.PI) * w, b2 = MathUtils.sin(f2 * MathUtils.PI) * w;
                sr.triangle(x - g, y + f1 * h, x + b1 + g, y + f1 * h, x + b2 + g, y + f2 * h);
                sr.triangle(x - g, y + f1 * h, x + b2 + g, y + f2 * h, x - g, y + f2 * h);
            }
        }
    }

    void market(Adventure a, float drift, int talking) {
        sky(drift);
        planet(320, 860, 90);
        comet(1500, 900, 0.7f, 4);
        icyGround(360);
        // bazaar tents
        for (int i = 0; i < 3; i++) {
            float x = 460 + i * 520;
            tri(x - 20, 560, x + 230, 760, x + 480, 560, i % 2 == 0 ? PINK : NEB1);
            box(x, 360, 8, 200, WOOD_D); box(x + 452, 360, 8, 200, WOOD_D);
        }
        // Zib's stall + Zib
        rbox(700, 250, 420, 120, 10, WOOD);
        zib(910, 360, talking == Content.MERCHANT);
        rbox(700, 340, 420, 40, 8, WOOD_L);
        // heat lamp display
        rbox(1080, 450, 150, 180, 10, METAL_D);
        for (int i = 0; i < 3; i++) { float lx = 1110 + i * 45; line(lx, 470, lx, 560, 6, METAL_L); dot(lx, 575, 18, GOLD); glow(lx, 575, 40, GOLD, 0.6f); }
        ui.text(ui.captionBold, "HOT!", 1080, 660, GOLD, 1, com.badlogic.gdx.utils.Align.center, 150, false);
        // junk pile
        float jx = 1260, jy = 230;
        circ(jx + 90, jy + 50, 70, METAL); circ(jx + 210, jy + 60, 80, METAL_D); circ(jx + 150, jy + 110, 60, METAL_L);
        box(jx + 30, jy + 120, 60, 40, WOOD); line(jx + 240, jy + 130, jx + 300, jy + 190, 8, METAL_L);
        circ(jx + 280, jy + 40, 30, PINK);
        if (!a.is("junk")) { line(jx + 120, jy + 160, jx + 140, jy + 200, 5, WHITE); dot(jx + 142, jy + 204, 7, WHITE); }
        // back to dock
        rbox(10, 230, 120, 70, 8, WOOD);
        ui.text(ui.captionBold, "‹ DOCK", 10, 274, GOLD, 1, com.badlogic.gdx.utils.Align.center, 120, false);
    }

    void zib(float cx, float y, boolean talking) {
        float bob = MathUtils.sin(t * 2.2f) * 4;
        rbox(cx - 55, y - 10 + bob, 110, 120, 40, ALIEN);
        circ(cx, y + 150 + bob, 52, ALIEN);
        for (int i = 0; i < 3; i++) { circ(cx - 26 + i * 26, y + 162 + bob + (i == 1 ? 10 : 0), 11, WHITE); dot(cx - 26 + i * 26, y + 162 + bob + (i == 1 ? 10 : 0), 5, OUT); }
        float m = talking ? Math.abs(MathUtils.sin(t * 18)) * 12 : 3;
        ui.shapes(); col(OUT); sr.ellipse(cx - 18, y + 122 + bob, 36, 4 + m, 14);
        // four arms
        for (int i = 0; i < 4; i++) {
            float side = i < 2 ? -1 : 1, hy = y + 60 + (i % 2) * 36 + bob;
            float wave = MathUtils.sin(t * 3 + i) * 12;
            line(cx + side * 50, hy, cx + side * 110, hy + 30 + wave, 14, OUT); line(cx + side * 50, hy, cx + side * 110, hy + 30 + wave, 8, ALIEN);
        }
    }

    void cantina(Adventure a, int talking) {
        vgrad(0, 0, 1920, 1080, Color.valueOf("1E0B3Aff"), Color.valueOf("2E1352ff"));
        ui.shapes();
        // window to space
        rbox(1180, 560, 260, 300, 20, SKY_TOP);
        glow(1310, 700, 140, NEB1, 1f); planet(1330, 760, 40);
        // shelves of bottles
        box(600, 700, 520, 14, WOOD_D); box(600, 820, 520, 14, WOOD_D);
        for (int i = 0; i < 12; i++) { Color bc = i % 3 == 0 ? GREEN : i % 3 == 1 ? PINK : GOLD; rbox(620 + i * 42, 714, 24, 60 + (i % 3) * 12, 6, bc); }
        for (int i = 0; i < 10; i++) rbox(640 + i * 46, 834, 22, 50 + (i % 2) * 20, 6, i % 2 == 0 ? NEB1 : ICE);
        // floor
        vgrad(0, 0, 1920, 360, WOOD_D, WOOD);
        // Dolores behind the bar
        dolores(900, 330, talking == Content.BARTENDER);
        rbox(700, 330, 480, 120, 10, WOOD);
        rbox(680, 440, 520, 26, 8, WOOD_L);
        // grog
        rbox(1030, 466, 70, 90, 10, c(ICE, 0.7f));
        for (int i = 0; i < 4; i++) dot(1050 + i * 12, 560 + ((t * 30 + i * 17) % 60), 6, c(WHITE, 0.7f));
        // Old Salt on a barrel
        rbox(450, 230, 140, 120, 20, WOOD);
        oldSalt(520, 340, a.is("sporked"), talking == Content.SALT);
        // EXIT sign (Mega-Malady has a stealable bulb)
        boolean noI = a.is("bulb");
        ui.round(1500, 720, 200, 80, 10, OUT, 1);
        ui.text(ui.h2, noI ? "EX T" : "EXIT", 1500, 790, Theme.DANGER, 1, com.badlogic.gdx.utils.Align.center, 200, false);
        // door out
        rbox(1780, 230, 140, 360, 16, WOOD_D);
        glow(1850, 420, 80, ICE, 0.5f);
        ui.text(ui.captionBold, "DOCK ›", 1780, 620, GOLD, 1, com.badlogic.gdx.utils.Align.center, 140, false);
    }

    void dolores(float cx, float y, boolean talking) {
        float bob = MathUtils.sin(t * 1.5f) * 3;
        rbox(cx - 50, y + 60 + bob, 100, 140, 24, Color.valueOf("7B2CBFff"));
        circ(cx, y + 250 + bob, 42, SKIN);
        // enormous beehive
        rbox(cx - 46, y + 270 + bob, 92, 160, 46, Color.valueOf("C77DFFff"));
        dot(cx - 14, y + 256 + bob, 5, OUT); dot(cx + 14, y + 256 + bob, 5, OUT);
        float m = talking ? Math.abs(MathUtils.sin(t * 18)) * 10 : 2;
        ui.shapes(); col(PINK); sr.ellipse(cx - 12, y + 226 + bob, 24, 4 + m, 12);
    }

    void oldSalt(float cx, float y, boolean happy, boolean talking) {
        float bob = MathUtils.sin(t * 1.1f) * 2;
        rbox(cx - 55, y + bob, 110, 120, 30, Color.valueOf("8B3A3Aff"));
        circ(cx, y + 160 + bob, 44, SKIN);
        // beard
        tri(cx - 44, y + 150 + bob, cx + 44, y + 150 + bob, cx, y + 60 + bob, BEARD);
        dot(cx, y + 148 + bob, 40, BEARD);
        // eye + patch
        dot(cx + 14, y + 172 + bob, 5, OUT); box(cx - 26, y + 164 + bob, 22, 16, OUT); line(cx - 44, y + 188 + bob, cx + 40, y + 160 + bob, 4, OUT);
        // tricorn
        tri(cx - 64, y + 196 + bob, cx + 64, y + 196 + bob, cx, y + 240 + bob, HAT);
        float m = talking ? Math.abs(MathUtils.sin(t * 18)) * 10 : 0;
        if (talking) { ui.shapes(); col(OUT); sr.ellipse(cx - 10, y + 132 + bob, 20, 4 + m, 10); }
        if (happy) line(cx + 60, y + 90 + bob, cx + 100, y + 150 + bob, 6, METAL_L);
        // peg leg
        line(cx + 20, y + bob, cx + 26, y - 100, 12, WOOD_D);
    }

    // ================= Barnaby =================

    /** Barnaby Spacklethorpe. feet at (x, y); depth scale from the floor band. */
    public void barnaby(float x, float y, float s, boolean left, boolean walking, boolean talking) {
        float d = left ? -1 : 1;
        float walk = walking ? MathUtils.sin(t * 11) : 0;
        float bob = walking ? Math.abs(MathUtils.sin(t * 11)) * 6 * s : MathUtils.sin(t * 1.6f) * 2 * s;
        // shadow
        ui.shapes(); col(OUT, 0.35f); sr.ellipse(x - 50 * s, y - 10 * s, 100 * s, 22 * s, 20);
        // legs
        line(x - 14 * s, y + 90 * s, x - 14 * s + walk * 18 * s, y, 22 * s, OUT); line(x - 14 * s, y + 90 * s, x - 14 * s + walk * 18 * s, y, 14 * s, PANTS);
        line(x + 14 * s, y + 90 * s, x + 14 * s - walk * 18 * s, y, 22 * s, OUT); line(x + 14 * s, y + 90 * s, x + 14 * s - walk * 18 * s, y, 14 * s, PANTS);
        ell(x - 14 * s + walk * 18 * s + d * 8 * s, y + 2 * s, 38 * s, 16 * s, HAT);
        ell(x + 14 * s - walk * 18 * s + d * 8 * s, y + 2 * s, 38 * s, 16 * s, HAT);
        // coat
        float by = y + 80 * s + bob;
        rbox(x - 42 * s, by, 84 * s, 120 * s, 18 * s, COAT);
        tri(x - 42 * s, by, x - 54 * s, by - 26 * s, x - 10 * s, by, COAT_D);
        tri(x + 42 * s, by, x + 54 * s, by - 26 * s, x + 10 * s, by, COAT_D);
        line(x, by + 4 * s, x, by + 116 * s, 4 * s, COAT_D);
        for (int i = 0; i < 3; i++) dot(x + 10 * s, by + 30 * s + i * 30 * s, 5 * s, GOLD);
        ui.shapes(); col(GOLD); sr.rect(x - 42 * s, by + 40 * s, 84 * s, 8 * s);
        // arms
        float sw = walking ? -walk : MathUtils.sin(t * 1.6f) * 0.1f;
        line(x - 38 * s, by + 105 * s, x - 48 * s + sw * 16 * s, by + 30 * s, 20 * s, OUT); line(x - 38 * s, by + 105 * s, x - 48 * s + sw * 16 * s, by + 30 * s, 12 * s, COAT);
        line(x + 38 * s, by + 105 * s, x + 48 * s - sw * 16 * s, by + 30 * s, 20 * s, OUT); line(x + 38 * s, by + 105 * s, x + 48 * s - sw * 16 * s, by + 30 * s, 12 * s, COAT);
        dot(x - 48 * s + sw * 16 * s, by + 28 * s, 9 * s, SKIN); dot(x + 48 * s - sw * 16 * s, by + 28 * s, 9 * s, SKIN);
        // head
        float hx = x + d * 4 * s, hy = by + 150 * s;
        circ(hx, hy, 36 * s, SKIN);
        // nose (long, pointy, very important)
        tri(hx + d * 20 * s, hy + 6 * s, hx + d * 58 * s, hy - 6 * s, hx + d * 18 * s, hy - 10 * s, Color.valueOf("E8A77Fff"));
        // sideburns
        box(hx - d * 30 * s - 5 * s, hy - 22 * s, 10 * s, 26 * s, Color.valueOf("8A4B2Aff"));
        // eye
        boolean blink = (t % 3.7f) < 0.1f;
        ui.shapes(); col(OUT); sr.ellipse(hx + d * 10 * s - 5 * s, hy + 6 * s, 10 * s, (blink ? 2 : 12) * s, 10);
        // mouth
        float m = talking ? Math.abs(MathUtils.sin(t * 17)) * 9 * s : 2 * s;
        sr.ellipse(hx + d * 12 * s - 8 * s, hy - 22 * s, 16 * s, 2 * s + m, 10);
        // tricorn hat with gold trim and a slightly crooked skull
        float tx = hx, ty = hy + 28 * s;
        tri(tx - 62 * s, ty, tx + 62 * s, ty, tx, ty + 56 * s, OUT);
        tri(tx - 56 * s, ty + 4 * s, tx + 56 * s, ty + 4 * s, tx, ty + 50 * s, HAT);
        line(tx - 56 * s, ty + 4 * s, tx + 56 * s, ty + 4 * s, 5 * s, GOLD);
        dot(tx, ty + 22 * s, 8 * s, WHITE); dot(tx - 3 * s, ty + 23 * s, 2 * s, OUT); dot(tx + 3 * s, ty + 23 * s, 2 * s, OUT);
    }

    public float depthScale(Adventure.Scene s, float y) {
        if (s.floorHi <= s.floorLo) return 1;
        return 1.0f - 0.18f * (y - s.floorLo) / (s.floorHi - s.floorLo);
    }

    // ================= star map =================

    public static final float[][] PLANET_POS = {{560, 560, 90}, {960, 760, 70}, {1340, 470, 80}, {1620, 820, 55}};
    static final Color[] PLANET_COL = {Color.valueOf("8FD3FFff"), Color.valueOf("FFD166ff"), Color.valueOf("FF5C8Aff"), Color.valueOf("6EE7B7ff")};

    public void starMap(Adventure a, int focus) {
        sky(MathUtils.sin(t * 0.1f) * 3);
        ui.shapes();
        // dotted route
        for (int i = 0; i < PLANET_POS.length - 1; i++) {
            float[] p = PLANET_POS[i], q = PLANET_POS[i + 1];
            for (int k = 0; k < 20; k++) { float f = k / 20f; dot(p[0] + (q[0] - p[0]) * f, p[1] + (q[1] - p[1]) * f, 4, c(GOLD, 0.45f)); }
        }
        for (int i = 0; i < PLANET_POS.length; i++) {
            float[] p = PLANET_POS[i];
            boolean locked = i > 0;
            float r = p[2] * (i == focus ? 1.08f + MathUtils.sin(t * 4) * 0.02f : 1);
            if (i == focus) glow(p[0], p[1], r * 2.2f, GOLD, 0.8f);
            circ(p[0], p[1], r, locked ? c(PLANET_COL[i], 0.45f) : PLANET_COL[i]);
            if (i == 0) { dot(p[0] - 20, p[1] + 20, 14, WHITE); }
            if (locked) { rbox(p[0] - 18, p[1] - 22, 36, 30, 6, METAL_L); ui.shapes(); col(OUT); ellRing(p[0], p[1] + 12, 12, 14, 0, 5); }
            ui.text(ui.bodyBold, Content.PLANETS[i][1], p[0] - 200, p[1] - r - 24, i == focus ? Theme.ACCENT : Theme.TEXT, locked ? 0.7f : 1, com.badlogic.gdx.utils.Align.center, 400, false);
        }
    }
}
