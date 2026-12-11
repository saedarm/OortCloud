package com.saedarm.malady;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ObjectFloatMap;
import com.badlogic.gdx.utils.ObjectIntMap;

/**
 * Immediate-mode UI: if (ui.button(...)) { ... }. Handles focus (mouse + keyboard),
 * states, motion and UI sounds, plus the shared draw helpers (rounded panels, text, key glyphs).
 * Layout units are 1920x1080; fonts are generated at real pixel size and scaled back down.
 */
public final class Ui {
    public static final int HERO = 0, LIST = 1, QUIT = 2, DANGER = 3, SECONDARY = 4, PLAIN = 5;

    public final ShapeRenderer sr = new ShapeRenderer();
    public final SpriteBatch batch = new SpriteBatch();
    final GlyphLayout gl = new GlyphLayout();
    final Sfx sfx; final Save save;
    public BitmapFont logo, logoSmall, h1, h2, button, buttonBold, body, bodyBold, caption, captionBold, speech, speechBig;
    float fontPx = -1;

    // input (filled by the screen each frame)
    public float mx, my, dt; public boolean clicked, rclicked, mouseMoved;
    public boolean up, down, left, right, confirm, back, tabPrev, tabNext, keyboard;
    public boolean shift;

    // focus
    final ObjectIntMap<String> focusBy = new ObjectIntMap<>(), countBy = new ObjectIntMap<>();
    String screen = ""; int focus, count, prevCount;
    final ObjectFloatMap<String> anim = new ObjectFloatMap<>();
    public float time;
    private int mode; // 0 none, 1 shapes, 2 batch

    public Ui(Sfx sfx, Save save) { this.sfx = sfx; this.save = save; }

    // ================= fonts =================

    public void fonts(int backBufferHeight) {
        float scale = backBufferHeight / 1080f;
        float bucket = scale <= 0.7f ? 0.667f : scale <= 1.05f ? 1f : scale <= 1.4f ? 1.333f : 2f;
        if (bucket == fontPx) return;
        fontPx = bucket;
        disposeFonts();
        FreeTypeFontGenerator disp = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Bangers-Regular.ttf"));
        FreeTypeFontGenerator med = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Poppins-Medium.ttf"));
        FreeTypeFontGenerator bold = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Poppins-Bold.ttf"));
        logo = gen(disp, Theme.LOGO, 0, null); logoSmall = gen(disp, Theme.LOGO_SMALL, 0, null);
        h1 = gen(disp, Theme.H1, 0, null); h2 = gen(disp, Theme.H2, 0, null);
        button = gen(med, Theme.BUTTON, 0, null); buttonBold = gen(bold, Theme.BUTTON_HERO, 0, null);
        body = gen(med, Theme.BODY, 0, null); bodyBold = gen(bold, Theme.BODY, 0, null);
        caption = gen(med, Theme.CAPTION, 0, null); captionBold = gen(bold, Theme.CAPTION, 0, null);
        speech = gen(bold, Theme.SPEECH, 3, Theme.BG); speechBig = gen(bold, 44, 3, Theme.BG);
        disp.dispose(); med.dispose(); bold.dispose();
    }

    BitmapFont gen(FreeTypeFontGenerator g, int size, float border, Color borderColor) {
        FreeTypeFontGenerator.FreeTypeFontParameter p = new FreeTypeFontGenerator.FreeTypeFontParameter();
        p.size = Math.round(size * fontPx);
        p.minFilter = Texture.TextureFilter.Linear; p.magFilter = Texture.TextureFilter.Linear;
        p.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "‹›·…—’“”";
        if (border > 0) { p.borderWidth = border * fontPx; p.borderColor = borderColor; p.borderStraight = false; }
        BitmapFont f = g.generateFont(p);
        f.getData().setScale(1f / fontPx);
        f.setUseIntegerPositions(false);
        f.getData().markupEnabled = false;
        return f;
    }

    void disposeFonts() {
        for (BitmapFont f : new BitmapFont[]{logo, logoSmall, h1, h2, button, buttonBold, body, bodyBold, caption, captionBold, speech, speechBig})
            if (f != null) f.dispose();
    }

    // ================= draw state =================

    public void shapes() { if (mode == 1) return; if (mode == 2) batch.end(); sr.begin(ShapeRenderer.ShapeType.Filled); mode = 1; Gdx.gl.glEnable(com.badlogic.gdx.graphics.GL20.GL_BLEND); }
    public void sprites() { if (mode == 2) return; if (mode == 1) sr.end(); batch.begin(); mode = 2; }
    public void flush() { if (mode == 1) sr.end(); if (mode == 2) batch.end(); mode = 0; }

    // ================= primitives =================

    public void rect(float x, float y, float w, float h, Color c, float alpha) {
        shapes(); sr.setColor(c.r, c.g, c.b, c.a * alpha); sr.rect(x, y, w, h);
    }

    public void round(float x, float y, float w, float h, float r, Color c, float alpha) {
        shapes(); sr.setColor(c.r, c.g, c.b, c.a * alpha);
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0.5f) { sr.rect(x, y, w, h); return; }
        sr.rect(x + r, y, w - 2 * r, h); sr.rect(x, y + r, r, h - 2 * r); sr.rect(x + w - r, y + r, r, h - 2 * r);
        sr.arc(x + r, y + r, r, 180, 90, 8); sr.arc(x + w - r, y + r, r, 270, 90, 8);
        sr.arc(x + w - r, y + h - r, r, 0, 90, 8); sr.arc(x + r, y + h - r, r, 90, 90, 8);
    }

    /** Surface panel with fake shadow and the 1px light-from-above edge. */
    public void panel(float x, float y, float w, float h, float alpha) {
        for (int i = 3; i >= 1; i--) round(x - i * 3, y - 8 - i * 3, w + i * 6, h + i * 6, Theme.RADIUS + i * 3, Color.BLACK, 0.12f * alpha);
        round(x, y, w, h, Theme.RADIUS, Theme.SURFACE, 0.95f * alpha);
        rect(x + Theme.RADIUS, y + h - 1, w - 2 * Theme.RADIUS, 1, Color.WHITE, 0.08f * alpha);
    }

    /** Focus ring: 3px accent outline drawn as an outer round rect. */
    public void ring(float x, float y, float w, float h, float a) {
        round(x - 3, y - 3, w + 6, h + 6, Theme.RADIUS + 3, Theme.ACCENT, a);
    }

    /** The signature detail: an icy comet whose tail points at the focused item. */
    public void comet(float x, float cy, float a) {
        shapes();
        float tail = 56;
        sr.rect(x - 64, cy - 3, tail, 6, c(Theme.ICE, 0), c(Theme.ICE, 0.7f * a), c(Theme.ICE, 0.7f * a), c(Theme.ICE, 0));
        sr.setColor(Theme.ICE.r, Theme.ICE.g, Theme.ICE.b, 0.25f * a); sr.circle(x - 12, cy, 14, 20);
        sr.setColor(Theme.BG.r, Theme.BG.g, Theme.BG.b, a); sr.circle(x - 12, cy, 11, 20);
        sr.setColor(Theme.ICE.r, Theme.ICE.g, Theme.ICE.b, a); sr.circle(x - 12, cy, 8, 20);
    }

    final Color tmp = new Color();
    Color c(Color base, float a) { return tmp.set(base.r, base.g, base.b, a).cpy(); }

    public float text(BitmapFont f, CharSequence s, float x, float y, Color col, float alpha, int align, float width, boolean wrap) {
        sprites();
        f.setColor(col.r, col.g, col.b, col.a * alpha);
        gl.setText(f, s, f.getColor(), width, align, wrap);
        f.draw(batch, gl, x, y);
        return gl.height;
    }

    public float text(BitmapFont f, CharSequence s, float x, float y, Color col) { return text(f, s, x, y, col, 1, Align.left, 0, false); }

    public float width(BitmapFont f, CharSequence s) { gl.setText(f, s); return gl.width; }
    public float height(BitmapFont f, CharSequence s, float width) { gl.setText(f, s, Color.WHITE, width, Align.left, true); return gl.height; }

    /** Round key glyph like a pad button, or a pill for keyboard keys. */
    public float key(String k, float x, float cy, Color col) {
        float w = Math.max(38, width(captionBold, k) + 20);
        round(x, cy - 19, w, 38, k.length() == 1 ? 19 : 10, col, 1);
        text(captionBold, k, x, cy + 11, Color.valueOf("111111"), 1, Align.center, w, false);
        return w;
    }

    /** Bottom-right prompt bar. pairs: key, label, key, label... */
    public void prompts(String... pairs) {
        float x = 1920 - Theme.SAFE_X, cy = Theme.SAFE_Y + 19;
        for (int i = pairs.length - 2; i >= 0; i -= 2) {
            float lw = width(body, pairs[i + 1]);
            x -= lw; text(body, pairs[i + 1], x, cy + 13, Theme.MUTED);
            String k = pairs[i];
            float kw = Math.max(38, width(captionBold, k) + 20);
            x -= 12 + kw;
            Color kc = k.equals("Enter") || k.equals("A") || k.equals("Click") ? Theme.KEY_A : k.equals("Esc") || k.equals("B") ? Theme.KEY_B
                    : k.equals("Y") || k.equals("H") || k.equals("R") ? Theme.KEY_Y : k.equals("G") || k.equals("X") ? Theme.KEY_X : Theme.MUTED;
            key(k, x, cy, kc);
            x -= 40;
        }
    }

    // ================= focus + widgets =================

    public void begin(String screenId) {
        if (!screenId.equals(screen)) { screen = screenId; }
        focus = focusBy.get(screen, 0);
        prevCount = countBy.get(screen, 0);
        count = 0;
        if (prevCount > 0) {
            if (up) { focus = (focus - 1 + prevCount) % prevCount; sfx.play("ui_move"); }
            if (down) { focus = (focus + 1) % prevCount; sfx.play("ui_move"); }
            if (focus >= prevCount) focus = prevCount - 1;
        }
    }

    public void end() { focusBy.put(screen, focus); countBy.put(screen, count); }

    public void setFocus(String screenId, int i) { focusBy.put(screenId, i); }

    /** Registers a focusable rect. Returns 0 idle, 1 focused, 2 activated. */
    int interact(float x, float y, float w, float h) {
        int idx = count++;
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        if (hover && mouseMoved && focus != idx) { focus = idx; sfx.play("ui_move"); }
        boolean f = focus == idx;
        if ((f && confirm) || (hover && clicked)) { confirm = false; clicked = false; return 2; }
        return f ? 1 : 0;
    }

    float ease(String id, boolean on, float inS, float outS) {
        float a = anim.get(id, 0), target = on ? 1 : 0, dur = on ? inS : outS;
        a += (target - a) * (1 - (float) Math.pow(0.001, dt / dur));
        anim.put(id, a);
        return save.reduceMotion ? target : a;
    }

    public boolean button(String id, String label, String sub, float x, float y, float w, float h, int style) {
        int s = interact(x, y, w, h);
        float a = ease(id, s > 0, 0.09f, 0.12f);
        float k = Interpolation.pow3Out.apply(a);
        float sc = 1 + 0.03f * k, shift = 6 * k;
        float bx = x + shift, bw = w * sc, bh = h * sc, by = y - (bh - h) / 2;
        if (s > 0) ring(bx, by, bw, bh, 1);
        Color fill = style == HERO ? Theme.PRIMARY : style == DANGER ? Theme.DANGER : style == SECONDARY ? Theme.SECONDARY : Theme.SURFACE;
        float fa = style == HERO || style == DANGER ? 1 : style == SECONDARY ? 0.75f : 0.88f * k;
        if (fa > 0.01f) round(bx, by, bw, bh, Theme.RADIUS, fill, fa);
        if (s > 0) comet(x, y + h / 2, k);
        Color tc = style == HERO || style == DANGER ? Theme.ON_PRIMARY : style == QUIT && s == 0 ? Theme.MUTED : Theme.TEXT;
        BitmapFont f = style == HERO || style == DANGER ? buttonBold : button;
        float ty = by + bh / 2 + f.getCapHeight() / 2;
        if (style == DANGER || style == SECONDARY) text(f, label, bx, ty, tc, 1, Align.center, bw, false);
        else text(f, label, bx + 32, ty, tc);
        if (sub != null) text(caption, sub, bx, by + bh / 2 + caption.getCapHeight() / 2, style == HERO ? Theme.ON_PRIMARY : Theme.MUTED, 0.75f, Align.right, bw - 32, false);
        if (s == 2) { sfx.play("ui_select"); return true; }
        return false;
    }

    public boolean tab(String id, String label, boolean selected, float x, float y, float h) {
        float w = width(button, label) + 56;
        boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
        if (selected) { round(x, y, w, h, Theme.RADIUS, Theme.SURFACE, 0.9f); rect(x, y, w, 4, Theme.PRIMARY, 1); }
        text(button, label, x + 28, y + h / 2 + button.getCapHeight() / 2, selected || hover ? Theme.TEXT : Theme.MUTED);
        lastTabW = w;
        if (hover && clicked && !selected) { clicked = false; sfx.play("ui_toggle"); return true; }
        return false;
    }
    public float lastTabW;

    /** Settings row frame; returns interaction state. */
    int row(String id, String label, float x, float y, float w, float h) {
        int s = interact(x, y, w, h);
        float a = ease(id, s > 0, 0.09f, 0.12f), k = Interpolation.pow3Out.apply(a);
        float bx = x + 6 * k;
        if (s > 0) { ring(bx, y, w, h, 1); round(bx, y, w, h, Theme.RADIUS, Theme.SECONDARY, 0.55f + 0.4f); comet(x, y + h / 2, k); }
        text(button, label, bx + 32, y + h / 2 + button.getCapHeight() / 2, Theme.TEXT);
        lastRowX = bx; return s;
    }
    float lastRowX;

    public boolean toggle(String id, String label, boolean on, float x, float y, float w, float h) {
        int s = row(id, label, x, y, w, h);
        boolean flip = s == 2 || (s == 1 && (left || right));
        if (flip) { on = !on; sfx.play("ui_toggle", 1, on ? 1.1f : 0.9f, 0); }
        float px = lastRowX + w - 32 - 72, py = y + h / 2 - 20;
        round(px, py, 72, 40, 20, on ? Theme.SUCCESS : Theme.MUTED, on ? 1 : 0.3f);
        shapes(); Color k = on ? Theme.BG : Theme.MUTED; sr.setColor(k); sr.circle(on ? px + 52 : px + 20, py + 20, 16, 20);
        return on;
    }

    public float slider(String id, String label, float v, float min, float max, float step, float x, float y, float w, float h, String fmt) {
        int s = row(id, label, x, y, w, h);
        float st = shift ? step / 5 : step;
        if (s >= 1 && left) { v = Math.max(min, v - st); sfx.play("ui_slider", 1, 0.6f + (v - min) / (max - min), 0); }
        if (s >= 1 && right) { v = Math.min(max, v + st); sfx.play("ui_slider", 1, 0.6f + (v - min) / (max - min), 0); }
        float tw = 300, tx = lastRowX + w - 32 - 72 - 24 - tw, ty = y + h / 2 - 5;
        boolean onTrack = mx >= tx - 10 && mx <= tx + tw + 10 && my >= y && my <= y + h;
        if (onTrack && Gdx.input.isButtonPressed(0)) v = min + (max - min) * Math.max(0, Math.min(1, (mx - tx) / tw));
        float f = (v - min) / (max - min);
        round(tx, ty, tw, 10, 5, Theme.BG, 0.7f);
        round(tx, ty, tw * f, 10, 5, Theme.PRIMARY, 1);
        shapes(); sr.setColor(Theme.TEXT); sr.circle(tx + tw * f, ty + 5, 14, 20);
        text(button, String.format(fmt, v * 100), lastRowX + w - 32, y + h / 2 + button.getCapHeight() / 2, Theme.TEXT, 1, Align.right, 0, false);
        return v;
    }

    public int stepper(String id, String label, int idx, String[] opts, float x, float y, float w, float h) {
        int s = row(id, label, x, y, w, h);
        int n = idx;
        if (s >= 1 && left) n = (idx - 1 + opts.length) % opts.length;
        if (s >= 1 && right || s == 2) n = (idx + 1) % opts.length;
        if (n != idx) sfx.play("ui_toggle");
        float right = lastRowX + w - 32;
        text(bodyBold, "›", right - 20, y + h / 2 + 10, Theme.ACCENT);
        text(buttonBold, opts[n], right - 40 - 280, y + h / 2 + buttonBold.getCapHeight() / 2, Theme.TEXT, 1, Align.center, 280, false);
        text(bodyBold, "‹", right - 40 - 280 - 20, y + h / 2 + 10, Theme.ACCENT);
        return n;
    }

    /** A plain focusable row that just shows a value (controls list). */
    public void info(String id, String label, String value, float x, float y, float w, float h) {
        row(id, label, x, y, w, h);
        text(bodyBold, value, lastRowX + w - 32, y + h / 2 + bodyBold.getCapHeight() / 2, Theme.ACCENT, 1, Align.right, 0, false);
    }

    public void dispose() { disposeFonts(); sr.dispose(); batch.dispose(); }
}
