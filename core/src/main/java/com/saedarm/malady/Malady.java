package com.saedarm.malady;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;

import java.util.List;

/** The game screen: menus, scene drawing, HUD, speech, dialogue, duels. Rules live in Adventure + Content. */
public final class Malady extends ApplicationAdapter {
    enum Screen { TITLE, PLAY, PAUSE, SETTINGS, CREDITS }
    enum Modal { NONE, QUIT, QUIT_TITLE, NEW_GAME, END }

    // launcher flags
    public boolean solo, autoplay, mega; public String shotFile, startScreen; public float shotSeconds = -1; public float forceMx = -1, forceMy = -1;

    Save save; Sfx sfx; Ui ui; Art art;
    final OrthographicCamera cam = new OrthographicCamera();
    FitViewport vp;
    Adventure game; Bot bot; float botWait;
    Screen screen = Screen.TITLE, settingsBack = Screen.TITLE;
    Modal modal = Modal.NONE; float modalT;
    int settingsTab; float time, acc, stepT, blipT, blipLeft, fade, shake, rewindFx, deathFx, screenFade = 1;
    boolean tabHeld; String motherLast = "Press H any time and I'll tell you what to do. I'll also judge you, but that's included for free.";
    final Array<String> toasts = new Array<>(); final Array<Float> toastT = new Array<>();
    final Vector2 v = new Vector2();
    int choiceFocus;
    boolean endShown;

    // raw input latched between frames
    boolean kUp, kDown, kLeft, kRight, kConfirm, kBack, kQ, kE, kH, kG, kSpace, lClick, rClick, mMoved;
    int kNum = -1;

    @Override public void create() {
        save = new Save();
        sfx = new Sfx(save);
        ui = new Ui(sfx, save);
        art = new Art(ui);
        vp = new FitViewport(1920, 1080, cam);
        vp.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);
        ui.fonts(Gdx.graphics.getBackBufferHeight());
        try {
            Pixmap pm = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
            Gdx.graphics.setCursor(Gdx.graphics.newCursor(pm, 0, 0)); pm.dispose();
        } catch (Throwable ignored) {}
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override public boolean keyDown(int k) {
                switch (k) {
                    case Input.Keys.UP: case Input.Keys.W: kUp = true; break;
                    case Input.Keys.DOWN: case Input.Keys.S: kDown = true; break;
                    case Input.Keys.LEFT: case Input.Keys.A: kLeft = true; break;
                    case Input.Keys.RIGHT: case Input.Keys.D: kRight = true; break;
                    case Input.Keys.ENTER: case Input.Keys.NUMPAD_ENTER: kConfirm = true; break;
                    case Input.Keys.SPACE: kSpace = true; kConfirm = true; break;
                    case Input.Keys.ESCAPE: case Input.Keys.BACKSPACE: kBack = true; break;
                    case Input.Keys.Q: kQ = true; break;
                    case Input.Keys.E: kE = true; break;
                    case Input.Keys.H: kH = true; break;
                    case Input.Keys.G: kG = true; break;
                    case Input.Keys.TAB: tabHeld = true; break;
                    case Input.Keys.F11: save.fullscreen = !save.fullscreen; applyVideo(); save.store(); break;
                    default: if (k >= Input.Keys.NUM_1 && k <= Input.Keys.NUM_9) kNum = k - Input.Keys.NUM_1;
                }
                ui.keyboard = true;
                return true;
            }
            @Override public boolean keyUp(int k) { if (k == Input.Keys.TAB) tabHeld = false; return true; }
            @Override public boolean touchDown(int x, int y, int p, int b) { if (b == 0) lClick = true; if (b == 1) rClick = true; ui.keyboard = false; return true; }
            @Override public boolean mouseMoved(int x, int y) { mMoved = true; ui.keyboard = false; return true; }
            @Override public boolean touchDragged(int x, int y, int p) { mMoved = true; return true; }
        });
        applyVideo();
        sfx.music(false);
        if (solo || autoplay) newGame(mega ? Adventure.Diff.MEGA : Adventure.Diff.CASUAL);
        if (autoplay) bot = new Bot(Bot.Mode.WALKTHROUGH, 1, 1, game);
        if (startScreen != null) startAt(startScreen);
    }

    void applyVideo() {
        try {
            if (save.fullscreen) Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
            else if (Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode(1600, 900);
            Gdx.graphics.setVSync(save.vsync);
        } catch (Throwable ignored) {}
    }

    /** Debug: jump straight to a screen for screenshots. */
    void startAt(String s) {
        switch (s) {
            case "settings": screen = Screen.SETTINGS; break;
            case "credits": screen = Screen.CREDITS; break;
            case "quit": modal = Modal.QUIT; break;
            case "newgame": modal = Modal.NEW_GAME; break;
            default: break;
        }
        if (s.equals("title") || s.equals("settings") || s.equals("credits") || s.equals("quit") || s.equals("newgame")) return;
        if (game == null) newGame(mega ? Adventure.Diff.MEGA : Adventure.Diff.CASUAL);
        Adventure a = game;
        a.lines.clear(); a.line = null;
        switch (s) {
            case "pause": a.complete("heat"); a.set("couch"); a.give("lamp"); screen = Screen.PAUSE; break;
            case "dock": a.goTo("dock", 980, 250); a.lines.clear(); a.give("doubloon"); a.give("spork"); break;
            case "hud": a.goTo("dock", 980, 250); a.lines.clear(); a.set("thawed"); a.complete("heat"); a.complete("thaw");
                a.give("lamp"); a.give("spork"); a.give("doubloon"); a.held = null; a.say(Content.BARNABY, "Gordon, how do you insult a vending machine?"); break;
            case "market": a.goTo("market", 600, 250); a.lines.clear(); Content.zibTalk(a); a.lines.clear(); break;
            case "cantina": a.goTo("cantina", 1300, 250); a.lines.clear(); a.set("sporked");
                a.comebacks.add(1); a.comebacks.add(3); Content.saltTalk(a); a.lines.clear(); break;
            case "starmap": a.goTo("starmap", 0, 0); a.lines.clear(); break;
            case "end": { Bot b = new Bot(Bot.Mode.WALKTHROUGH, 1, 3, a); for (int i = 0; i < 400000 && !a.ended; i++) { b.update(a, true); a.tick(); a.events.clear(); } a.lines.clear(); a.line = null; break; }
            default: break;
        }
        screen = s.equals("pause") ? Screen.PAUSE : Screen.PLAY;
        sfx.music(true);
    }

    void newGame(Adventure.Diff d) {
        game = new Adventure(d, System.nanoTime());
        game.textSpeed = save.textSpeed; game.deathsOn = save.deaths;
        endShown = false;
        screen = Screen.PLAY; screenFade = 0;
        sfx.music(true);
        save.saveGame(game);
    }

    void continueGame() {
        String s = save.game();
        game = new Adventure(Adventure.diffOf(s), System.nanoTime());
        game.read(s); game.lines.clear(); game.line = null;
        game.textSpeed = save.textSpeed; game.deathsOn = save.deaths;
        endShown = game.ended;
        screen = Screen.PLAY; screenFade = 0;
        sfx.music(true);
        game.barnaby("Right. Where was I? Oh yes. Being a legend.");
    }

    @Override public void resize(int w, int h) { vp.update(w, h, true); ui.fonts(Gdx.graphics.getBackBufferHeight()); }

    // ================= frame =================

    @Override public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 1 / 20f);
        time += dt; ui.time = time; ui.dt = dt;
        vp.unproject(v.set(Gdx.input.getX(), Gdx.input.getY()));
        ui.mx = forceMx >= 0 ? forceMx : v.x; ui.my = forceMy >= 0 ? forceMy : v.y;
        ui.clicked = lClick; ui.rclicked = rClick; ui.mouseMoved = mMoved;
        ui.up = kUp; ui.down = kDown; ui.left = kLeft; ui.right = kRight; ui.confirm = kConfirm; ui.back = kBack;
        ui.tabPrev = kQ; ui.tabNext = kE; ui.shift = Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT);

        if (screen == Screen.PLAY && modal == Modal.NONE) updatePlay(dt);
        sfx.update(dt, modal != Modal.NONE);

        ScreenUtils.clear(Theme.BG);
        vp.apply();
        ui.sr.setProjectionMatrix(cam.combined); ui.batch.setProjectionMatrix(cam.combined);
        Gdx.gl.glEnable(GL20.GL_BLEND); Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        boolean modalOpen = modal != Modal.NONE;
        if (modalOpen) { ui.up = ui.down = false; } // modal owns navigation
        switch (screen) {
            case TITLE: drawTitle(modalOpen); break;
            case PLAY: drawPlay(); if (!modalOpen) drawPlayHud(); break;
            case PAUSE: drawPlay(); drawPause(modalOpen); break;
            case SETTINGS: drawBackdrop(); drawSettings(modalOpen); break;
            case CREDITS: drawBackdrop(); drawCredits(modalOpen); break;
        }
        if (modalOpen) { ui.up = kUp; ui.down = kDown; ui.confirm = kConfirm; ui.clicked = lClick; ui.back = kBack; drawModal(dt); }
        drawToasts(dt);
        if (screenFade < 1) { screenFade = Math.min(1, screenFade + dt * 4); ui.rect(0, 0, 1920, 1080, Color.BLACK, 1 - screenFade); }
        drawCursor();
        ui.flush();

        kUp = kDown = kLeft = kRight = kConfirm = kBack = kQ = kE = kH = kG = kSpace = lClick = rClick = mMoved = false; kNum = -1;

        if (shotFile != null && shotSeconds >= 0 && time >= shotSeconds) {
            Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
            PixmapIO.writePNG(Gdx.files.absolute(shotFile), pm, -1, true);
            pm.dispose();
            Gdx.app.exit();
            shotSeconds = -1;
        }
    }

    // ================= gameplay update =================

    void updatePlay(float dt) {
        Adventure a = game;
        if (kBack) { if (a.held != null) a.held = null; else { screen = Screen.PAUSE; sfx.play("ui_open"); ui.setFocus("pause", 0); } return; }
        boolean talking = a.line != null || !a.lines.isEmpty();
        boolean menuOpen = !a.choices.isEmpty() || (a.battle != null && a.battle.insult >= 0);
        if (kSpace && talking) a.skipLine();
        if (!autoplay) {
            if (kH && !talking && !menuOpen && a.battle == null) { Content.hint(a); }
            if (kG && a.is("thawed") && !talking && !menuOpen && a.battle == null) Content.gordonTalk(a);
            if (menuOpen && !talking) {
                int n = menuOptions().size();
                if (kUp) { choiceFocus = (choiceFocus - 1 + n) % n; sfx.play("ui_move"); }
                if (kDown) { choiceFocus = (choiceFocus + 1) % n; sfx.play("ui_move"); }
                if (kNum >= 0 && kNum < n) { a.choose(kNum); choiceFocus = 0; sfx.play("ui_select"); }
                else if (kConfirm && !kSpace) { a.choose(choiceFocus); choiceFocus = 0; sfx.play("ui_select"); }
            }
            if (lClick || rClick) handleClick(lClick ? 0 : 1, talking, menuOpen);
        }
        acc += dt;
        while (acc >= Adventure.DT) {
            acc -= Adventure.DT;
            if (bot != null) {
                botWait -= Adventure.DT;
                if (botWait <= 0 && !a.ended) { boolean was = a.busy(); bot.update(a, false); if (!was && a.busy()) botWait = 0.5f; else if (a.choices.isEmpty() && a.battle == null) botWait = 0.15f; else botWait = 0.6f; }
            }
            a.tick();
        }
        handleEvents(dt);
        if (a.ended && a.line == null && a.lines.isEmpty() && !endShown) { endShown = true; modal = Modal.END; modalT = 0; ui.setFocus("modal", 0); save.saveGame(a); }
    }

    List<String> menuOptions() {
        Adventure a = game;
        if (a.battle != null) return a.battleOptions();
        java.util.ArrayList<String> o = new java.util.ArrayList<>();
        for (Adventure.Choice c : a.choices) o.add(c.text);
        return o;
    }

    void handleClick(int button, boolean talking, boolean menuOpen) {
        Adventure a = game;
        float mx = ui.mx, my = ui.my;
        if (talking) { a.skipLine(); return; }
        if (menuOpen) {
            int i = choiceAt(mx, my);
            if (i >= 0 && button == 0) { a.choose(i); choiceFocus = 0; sfx.play("ui_select"); }
            return;
        }
        if (a.battle != null) return;
        // HUD chips
        if (my >= 1080 - Theme.SAFE_Y - 64 && my <= 1080 - Theme.SAFE_Y) {
            if (mx >= hintX && mx <= hintX + hintW) { Content.hint(a); return; }
            if (a.is("thawed") && mx >= gordonX && mx <= gordonX + gordonW) { Content.gordonTalk(a); return; }
        }
        if (a.scene.equals("starmap")) { starMapClick(button); return; }
        // inventory
        int slot = slotAt(mx, my);
        if (slot >= 0) {
            if (slot < a.inv.size()) {
                String item = a.inv.get(slot);
                if (button == 1) { a.held = null; a.barnaby(Content.itemLook(item)); }
                else if (a.held != null && !a.held.equals(item)) a.combine(a.held, item);
                else { a.holdItem(item); sfx.play("ui_toggle"); }
            } else if (button == 1) a.held = null;
            return;
        }
        if (my < invTop()) { if (button == 1 && a.held != null) a.held = null; return; }
        a.click(mx, my, button);
    }

    void starMapClick(int button) {
        Adventure a = game;
        if (ui.mx >= Theme.SAFE_X && ui.mx <= Theme.SAFE_X + 320 && ui.my >= Theme.SAFE_Y && ui.my <= Theme.SAFE_Y + 72) { Content.leaveMap(a); return; }
        for (int i = 0; i < Art.PLANET_POS.length; i++) {
            float[] p = Art.PLANET_POS[i];
            if (Vector2.dst(ui.mx, ui.my, p[0], p[1]) < p[2] + 20) { if (button == 0) { Content.travel(a, i); sfx.play(i == 0 ? "ui_select" : "ui_error"); } else a.say(Content.MOTHER, Content.PLANETS[i][2]); return; }
        }
    }

    void handleEvents(float dt) {
        Adventure a = game;
        for (Adventure.Event e : a.events) {
            switch (e.type) {
                case Adventure.E_SAY:
                    if (a.line != null) { blipLeft = Math.min(a.line.t * 0.8f, a.line.text.length() * 0.035f); if (e.a == Content.MOTHER) motherLast = a.line.text; }
                    break;
                case Adventure.E_PICKUP: sfx.play("pickup"); if (e.a >= 0 && e.a < a.inv.size()) toast("Got: " + Content.itemName(a.inv.get(e.a))); break;
                case Adventure.E_TODO: sfx.play("todo"); if (e.a >= 0) toast("Done: " + a.todoText.get(a.todoOrder.get(e.a))); save.saveGame(a); break;
                case Adventure.E_SCENE: screenFade = 0; save.saveGame(a); break;
                case Adventure.E_DEATH: sfx.play("death"); deathFx = 1; break;
                case Adventure.E_REWIND: sfx.play("rewind"); rewindFx = 1; screenFade = 0.3f; break;
                case Adventure.E_INSULT_OK: sfx.play("insult_ok"); if (!save.reduceMotion) shake = 0.35f; break;
                case Adventure.E_INSULT_BAD: sfx.play("insult_bad"); break;
                case Adventure.E_BATTLE_WIN: sfx.play("battle_win"); break;
                case Adventure.E_BATTLE_LOSE: sfx.play("battle_lose"); break;
                case Adventure.E_VEND: sfx.play("vend"); break;
                case Adventure.E_THAW: sfx.play("thaw"); break;
                case Adventure.E_FAIL: sfx.play("fail"); break;
                case Adventure.E_USE: sfx.play("use", 0.8f, 1, 0); break;
                case Adventure.E_HINT: sfx.play("hint"); break;
                case Adventure.E_LEARN: sfx.play("learn"); toast("Learned a comeback (" + a.comebacks.size() + " of " + Content.INSULTS.length + ")"); break;
                case Adventure.E_END: sfx.play("end"); break;
            }
        }
        a.events.clear();
        if (a.walking) { stepT -= dt; if (stepT <= 0) { stepT = 0.3f; sfx.play("step", 0.8f, 0.9f + MathUtils.random(0.2f), (a.px - 960) / 960f); } } else stepT = 0;
        if (a.line != null && save.blips && blipLeft > 0) {
            blipLeft -= dt; blipT -= dt;
            if (blipT <= 0) { blipT = 0.075f + MathUtils.random(0.03f); sfx.play("blip", 0.7f, Theme.VOICE[a.line.who] * (0.94f + MathUtils.random(0.12f)), 0); }
        }
        shake = Math.max(0, shake - dt); rewindFx = Math.max(0, rewindFx - dt * 1.4f); deathFx = Math.max(0, deathFx - dt * 0.5f);
    }

    void toast(String s) { toasts.insert(0, s); toastT.insert(0, 0f); if (toasts.size > 3) { toasts.pop(); toastT.pop(); } }

    // ================= drawing: play =================

    int talkingWho() { return game != null && game.line != null ? game.line.who : -1; }

    void drawPlay() {
        Adventure a = game;
        float sx = shake > 0 ? MathUtils.random(-8f, 8f) * shake / 0.35f : 0;
        cam.position.set(960 + sx, 540, 0); cam.update();
        ui.sr.setProjectionMatrix(cam.combined); ui.batch.setProjectionMatrix(cam.combined);
        if (a.scene.equals("starmap")) {
            art.t = time; art.starMap(a, planetHover());
        } else {
            art.scene(a, a.scene, time, talkingWho());
            Adventure.Scene s = a.scenes.get(a.scene);
            if (tabHeld || save.highlight) highlights();
            art.barnaby(a.px, a.py, art.depthScale(s, a.py), a.facingLeft, a.walking, talkingWho() == Content.BARNABY);
        }
        cam.position.set(960, 540, 0); cam.update();
        ui.sr.setProjectionMatrix(cam.combined); ui.batch.setProjectionMatrix(cam.combined);
        if (deathFx > 0) ui.rect(0, 0, 1920, 1080, Theme.DANGER, 0.25f * deathFx);
        if (rewindFx > 0) {
            for (int i = 0; i < 27; i++) ui.rect(0, i * 40 + (time * 900) % 40, 1920, 6, Color.WHITE, 0.08f * rewindFx);
            ui.text(ui.h1, "<<  REWIND", 96, 980, Theme.TEXT, rewindFx, Align.left, 0, false);
        }
        drawSpeech();
    }

    int planetHover() {
        for (int i = 0; i < Art.PLANET_POS.length; i++) if (Vector2.dst(ui.mx, ui.my, Art.PLANET_POS[i][0], Art.PLANET_POS[i][1]) < Art.PLANET_POS[i][2] + 20) return i;
        return -1;
    }

    void highlights() {
        for (Adventure.Hot h : game.hots) {
            if (!h.scene.equals(game.scene) || !h.visible.test(game)) continue;
            float cx = h.x + h.w / 2, cy = h.y + h.h / 2;
            ui.shapes(); ui.sr.setColor(Theme.ACCENT); ui.sr.circle(cx, cy, 10, 16);
            ui.sr.setColor(Theme.BG); ui.sr.circle(cx, cy, 5, 12);
            ui.text(ui.captionBold, h.name, cx - 200, cy - 18, Theme.ACCENT, 1, Align.center, 400, false);
        }
    }

    void drawSpeech() {
        Adventure a = game;
        if (a.line == null) return;
        int who = a.line.who;
        float scale = save.textSize;
        ui.speech.getData().setScale(scale / ui.fontPx);
        float w = 900, ax, ay;
        if (who == Content.NARRATOR) {
            float h = ui.height(ui.speech, a.line.text, 1400);
            ui.panel(240, 900 - h - 40, 1440, h + 64, 0.92f);
            ui.text(ui.speech, a.line.text, 260, 900, Theme.SPEAKER[who], 1, Align.center, 1400, true);
            ui.speech.getData().setScale(1 / ui.fontPx);
            return;
        }
        if (who == Content.BARNABY) {
            float s = art.depthScale(a.scenes.get(a.scene), a.py);
            ax = a.px; ay = a.py + 330 * s;
        } else {
            Adventure.Hot src = null;
            for (Adventure.Hot h : a.hots) if (h.speaker == who && h.scene.equals(a.scene)) { src = h; break; }
            if (src != null) { ax = src.x + src.w / 2; ay = src.y + src.h + 50; }
            else if (who == Content.GORDON) { ax = gordonX + gordonW / 2; ay = 900; }
            else if (who == Content.MOTHER) { ax = hintX; ay = 900; }
            else { ax = 960; ay = 820; }
        }
        float h = ui.height(ui.speech, a.line.text, w);
        ay = Math.min(ay + h, 1080 - Theme.SAFE_Y - 90);
        ax = MathUtils.clamp(ax, Theme.SAFE_X + w / 2, 1920 - Theme.SAFE_X - w / 2);
        if (save.names && !Content.SPEAKER_NAMES[who].isEmpty())
            ui.text(ui.captionBold, Content.SPEAKER_NAMES[who].toUpperCase(), ax - w / 2, ay + 32, Theme.SPEAKER[who], 0.9f, Align.center, w, false);
        ui.text(ui.speech, a.line.text, ax - w / 2, ay, Theme.SPEAKER[who], 1, Align.center, w, true);
        ui.speech.getData().setScale(1 / ui.fontPx);
    }

    float hintX, hintW, gordonX, gordonW;

    void drawPlayHud() {
        Adventure a = game;
        boolean talking = a.line != null || !a.lines.isEmpty();
        boolean menuOpen = !talking && (!a.choices.isEmpty() || (a.battle != null && a.battle.insult >= 0));
        // to-do (top-left)
        String id = a.currentTodo();
        String todo = id == null ? "Chapter One complete" : a.todoText.get(id);
        float tw = 560, th = 40 + ui.height(ui.bodyBold, todo, tw - 56) + 44;
        float ty = 1080 - Theme.SAFE_Y - th;
        ui.panel(Theme.SAFE_X, ty, tw, th, 0.95f);
        ui.text(ui.caption, "TO-DO  ·  " + a.todosDone() + " OF " + a.todoOrder.size(), Theme.SAFE_X + 28, ty + th - 24, Theme.MUTED);
        ui.text(ui.bodyBold, todo, Theme.SAFE_X + 28, ty + th - 62, Theme.TEXT, 1, Align.left, tw - 56, true);
        // chips (top-right)
        float cy = 1080 - Theme.SAFE_Y - 64;
        hintW = 60 + ui.width(ui.body, "Hint") + 16 + 38 + 24;
        hintX = 1920 - Theme.SAFE_X - hintW;
        ui.panel(hintX, cy, hintW, 64, 0.95f);
        ui.shapes(); ui.sr.setColor(Theme.DANGER); ui.sr.circle(hintX + 36, cy + 32, 14, 20); ui.sr.setColor(Theme.BG); ui.sr.circle(hintX + 36, cy + 32, 7, 16);
        ui.text(ui.body, "Hint", hintX + 60, cy + 32 + 10, Theme.TEXT);
        ui.key("H", hintX + hintW - 24 - 38, cy + 32, Theme.KEY_Y);
        if (a.is("thawed")) {
            gordonW = 24 + ui.width(ui.body, "Gordon") + 16 + 38 + 24;
            gordonX = hintX - 16 - gordonW;
            ui.panel(gordonX, cy, gordonW, 64, 0.95f);
            ui.text(ui.body, "Gordon", gordonX + 24, cy + 42, Theme.TEXT);
            ui.key("G", gordonX + gordonW - 24 - 38, cy + 32, Theme.KEY_X);
        } else gordonW = 0;
        if (a.scene.equals("starmap")) { drawStarMapHud(); return; }
        if (menuOpen) { drawChoices(); return; }
        drawInventory();
        if (!talking && a.battle == null && !a.ended) drawHover();
        if (!talking) ui.prompts("R-Click", "Look", "Tab", "Show all", "Esc", "Pause");
    }

    float invTop() { return Theme.SAFE_Y + 128; }
    int slotCount() { return Math.max(6, game.inv.size()); }
    float invX() { return Theme.SAFE_X; }
    int slotAt(float mx, float my) {
        if (my < Theme.SAFE_Y + 16 || my > Theme.SAFE_Y + 112) return -1;
        float x0 = invX() + 16;
        for (int i = 0; i < slotCount(); i++) if (mx >= x0 + i * 112 && mx <= x0 + i * 112 + 96) return i;
        return -1;
    }

    void drawInventory() {
        Adventure a = game;
        int n = slotCount(); float x = invX(), y = Theme.SAFE_Y, w = 16 + n * 112;
        ui.panel(x, y, w, 128, 0.92f);
        int hover = slotAt(ui.mx, ui.my);
        for (int i = 0; i < n; i++) {
            float sx = x + 16 + i * 112, sy = y + 16;
            ui.round(sx, sy, 96, 96, Theme.RADIUS, Theme.BG, 0.7f);
            if (i < a.inv.size()) {
                String it = a.inv.get(i);
                if (it.equals(a.held)) ui.ring(sx, sy, 96, 96, 1);
                else if (i == hover) ui.ring(sx, sy, 96, 96, 0.5f);
                if (it.equals(a.held)) ui.round(sx, sy, 96, 96, Theme.RADIUS, Theme.SURFACE, 1);
                else ui.round(sx, sy, 96, 96, Theme.RADIUS, Theme.BG, 0.7f);
                item(it, sx + 48, sy + 48, 1);
            }
        }
    }

    void item(String id, float cx, float cy, float s) {
        Art r = art;
        switch (id) {
            case "doubloon": r.circ(cx, cy, 30 * s, Art.GOLD); r.dot(cx, cy + 4 * s, 10 * s, Art.OUT); r.dot(cx - 4 * s, cy + 6 * s, 3 * s, Art.GOLD); r.dot(cx + 4 * s, cy + 6 * s, 3 * s, Art.GOLD); r.line(cx - 12 * s, cy - 12 * s, cx + 12 * s, cy - 12 * s, 4 * s, Art.OUT); break;
            case "lamp": case "lamp_empty":
                r.line(cx, cy - 30 * s, cx, cy + 10 * s, 8 * s, Art.METAL_L); r.box(cx - 22 * s, cy - 36 * s, 44 * s, 10 * s, Art.METAL);
                r.tri(cx - 30 * s, cy + 6 * s, cx + 30 * s, cy + 6 * s, cx, cy + 34 * s, Art.METAL_D);
                if (id.equals("lamp")) { r.glow(cx, cy + 4 * s, 34 * s, Art.GOLD, 1); r.dot(cx, cy + 4 * s, 10 * s, Art.GOLD); } break;
            case "bulb": r.circ(cx, cy + 8 * s, 20 * s, Color.valueOf("FFF3B0ff")); r.box(cx - 10 * s, cy - 26 * s, 20 * s, 16 * s, Art.METAL_L); break;
            case "spork": r.line(cx - 22 * s, cy - 26 * s, cx + 12 * s, cy + 10 * s, 8 * s, Art.METAL_L); r.circ(cx + 18 * s, cy + 18 * s, 14 * s, Art.METAL_L); for (int k = 0; k < 3; k++) r.line(cx + 12 * s + k * 7 * s, cy + 26 * s, cx + 16 * s + k * 7 * s, cy + 38 * s, 3 * s, Art.METAL_L); break;
            case "cure": r.rbox(cx - 20 * s, cy - 30 * s, 40 * s, 56 * s, 8 * s, Art.GREEN); r.box(cx - 14 * s, cy + 30 * s, 28 * s, 10 * s, Art.PINK); r.box(cx - 14 * s, cy - 10 * s, 28 * s, 16 * s, Art.WHITE); break;
            default: r.circ(cx, cy, 20 * s, Art.WHITE);
        }
    }

    void drawHover() {
        Adventure a = game;
        String title = null, l1 = null, l2 = null;
        int slot = slotAt(ui.mx, ui.my);
        if (slot >= 0 && slot < a.inv.size()) {
            String it = a.inv.get(slot);
            title = Content.itemName(it);
            if (a.held != null && !a.held.equals(it)) l1 = "Use " + Content.itemName(a.held) + " with " + title;
            else { l1 = a.held != null ? "Put it back" : "Pick it up"; l2 = "Look at it"; }
        } else if (ui.my > invTop()) {
            Adventure.Hot h = a.hotAt(ui.mx, ui.my);
            if (h != null) { title = h.name; l1 = a.verb(h, 0); l2 = a.held == null ? a.verb(h, 1) : null; }
        }
        if (title == null) return;
        float w = 40 + Math.max(ui.width(ui.captionBold, title.toUpperCase()), Math.max(ui.width(ui.body, l1) + 40, l2 == null ? 0 : ui.width(ui.body, l2) + 40));
        float h = l2 == null ? 104 : 148;
        float x = ui.mx + 40, y = ui.my - h - 20;
        if (x + w > 1920 - Theme.SAFE_X) x = ui.mx - 40 - w;
        if (y < invTop() + 8) y = ui.my + 40;
        y = Math.min(y, 1080 - Theme.SAFE_Y - h);
        ui.panel(x, y, w, h, 0.95f);
        ui.text(ui.captionBold, title.toUpperCase(), x + 20, y + h - 22, Theme.ACCENT);
        mouseIcon(x + 20, y + h - 82, true); ui.text(ui.body, l1, x + 52, y + h - 56, Theme.TEXT);
        if (l2 != null) { mouseIcon(x + 20, y + h - 126, false); ui.text(ui.body, l2, x + 52, y + h - 100, Theme.TEXT); }
    }

    void mouseIcon(float x, float y, boolean left) {
        ui.round(x, y, 22, 30, 11, Theme.MUTED, 1); ui.round(x + 2, y + 2, 18, 26, 9, Theme.SURFACE, 1);
        ui.rect(left ? x + 3 : x + 12, y + 15, 7, 11, Theme.ACCENT, 1);
    }

    int choiceAt(float mx, float my) {
        List<String> o = menuOptions();
        for (int i = 0; i < o.size(); i++) { float y = choiceY(i, o.size()); if (my >= y && my <= y + 56 && mx >= Theme.SAFE_X && mx <= 1920 - Theme.SAFE_X) return i; }
        return -1;
    }
    float choiceY(int i, int n) { return Theme.SAFE_Y + 24 + (n - 1 - i) * 60; }

    void drawChoices() {
        Adventure a = game;
        List<String> o = menuOptions();
        int n = o.size();
        float top = choiceY(0, n) + 56 + 24;
        boolean duel = a.battle != null;
        float head = duel ? 104 : 0;
        ui.panel(Theme.SAFE_X - 24, Theme.SAFE_Y, 1920 - 2 * Theme.SAFE_X + 48, top - Theme.SAFE_Y + head, 0.96f);
        if (duel) {
            ui.text(ui.caption, Content.SPEAKER_NAMES[a.battle.opponent].toUpperCase() + " SAYS  ·  " + a.battle.wins + " WON  ·  " + a.battle.losses + " LOST (OF " + a.battle.maxLosses + ")",
                    Theme.SAFE_X, top + head - 24, Theme.MUTED);
            ui.text(ui.bodyBold, "“" + Content.INSULTS[a.battle.insult][0] + "”", Theme.SAFE_X, top + head - 60, Theme.SPEAKER[a.battle.opponent]);
        }
        int hov = choiceAt(ui.mx, ui.my);
        if (hov >= 0 && mMoved) choiceFocus = hov;
        if (choiceFocus >= n) choiceFocus = 0;
        for (int i = 0; i < n; i++) {
            float y = choiceY(i, n);
            boolean f = i == choiceFocus;
            if (f) { ui.round(Theme.SAFE_X, y, 1920 - 2 * Theme.SAFE_X, 56, Theme.RADIUS, Theme.SECONDARY, 0.8f); ui.comet(Theme.SAFE_X, y + 28, 1); }
            ui.text(ui.captionBold, (i + 1) + ".", Theme.SAFE_X + 24, y + 38, Theme.MUTED);
            ui.text(ui.button, o.get(i), Theme.SAFE_X + 64, y + 40, f ? Theme.ACCENT : Theme.TEXT);
        }
        ui.prompts("1-9", "Pick", "Enter", "Say it");
    }

    void drawStarMapHud() {
        ui.text(ui.h2, "STAR MAP", 960 - 300 + 4, 1080 - Theme.SAFE_Y - 4, Theme.SECONDARY, 1, Align.center, 600, false);
        ui.text(ui.h2, "STAR MAP", 960 - 300, 1080 - Theme.SAFE_Y, Theme.ACCENT, 1, Align.center, 600, false);
        int p = planetHover();
        if (p >= 0) {
            ui.panel(1920 - Theme.SAFE_X - 620, 160, 620, 150, 0.95f);
            ui.text(ui.bodyBold, Content.PLANETS[p][1], 1920 - Theme.SAFE_X - 590, 270, Theme.TEXT);
            ui.text(ui.body, Content.PLANETS[p][2], 1920 - Theme.SAFE_X - 590, 230, Theme.MUTED, 1, Align.left, 560, true);
        }
        boolean hb = ui.mx >= Theme.SAFE_X && ui.mx <= Theme.SAFE_X + 320 && ui.my >= Theme.SAFE_Y && ui.my <= Theme.SAFE_Y + 72;
        ui.round(Theme.SAFE_X, Theme.SAFE_Y, 320, 72, Theme.RADIUS, hb ? Theme.PRIMARY : Theme.SURFACE, 0.95f);
        ui.text(ui.button, "Back to the ship", Theme.SAFE_X + 32, Theme.SAFE_Y + 48, hb ? Theme.ON_PRIMARY : Theme.TEXT);
        ui.prompts("Click", "Travel", "Esc", "Pause");
    }

    void drawCursor() {
        if (ui.keyboard && screen != Screen.PLAY) return;
        float x = ui.mx, y = ui.my;
        if (game != null && game.held != null && screen == Screen.PLAY) { item(game.held, x + 30, y - 30, 0.8f); }
        boolean overHot = screen == Screen.PLAY && game != null && game.hotAt(x, y) != null && y > invTop();
        float r = overHot ? 22 : 16;
        ui.shapes();
        ui.sr.setColor(Theme.BG); ui.sr.rectLine(x - r - 2, y, x + r + 2, y, 8); ui.sr.rectLine(x, y - r - 2, x, y + r + 2, 8);
        ui.sr.setColor(overHot ? Theme.ACCENT : Theme.TEXT); ui.sr.rectLine(x - r, y, x + r, y, 4); ui.sr.rectLine(x, y - r, x, y + r, 4);
    }

    void drawToasts(float dt) {
        for (int i = toasts.size - 1; i >= 0; i--) {
            float t = toastT.get(i) + dt; toastT.set(i, t);
            if (t > 3.05f) { toasts.removeIndex(i); toastT.removeIndex(i); continue; }
            float a = t < 0.2f ? t / 0.2f : t > 2.8f ? (3.05f - t) / 0.25f : 1;
            float w = ui.width(ui.body, toasts.get(i)) + 72, x = 1920 - Theme.SAFE_X - w + (1 - a) * 40, y = 1080 - Theme.SAFE_Y - 64 - 24 - 72 - i * 84;
            ui.panel(x, y, w, 64, a);
            ui.rect(x, y, 6, 64, Theme.SUCCESS, a);
            ui.text(ui.body, toasts.get(i), x + 32, y + 42, Theme.TEXT, a, Align.left, 0, false);
        }
    }

    // ================= menus =================

    void drawBackdrop() {
        if (game != null && (screen == Screen.SETTINGS || screen == Screen.CREDITS) && settingsBack == Screen.PAUSE) { drawPlay(); }
        else menuScene();
        ui.rect(0, 0, 1920, 1080, Theme.BG, 0.65f);
        shade(0.94f, 0.8f, 0.55f, 0.8f);
    }

    Adventure menuGame;
    void menuScene() {
        if (menuGame == null) { menuGame = new Adventure(Adventure.Diff.CASUAL, 1); menuGame.lines.clear(); menuGame.goTo("dock", 980, 260); menuGame.lines.clear(); }
        float drift = save.reduceMotion ? 0 : MathUtils.sin(time * 0.2f) * 24;
        cam.position.set(960 - drift, 540, 0); cam.update();
        ui.sr.setProjectionMatrix(cam.combined); ui.batch.setProjectionMatrix(cam.combined);
        art.menu = true; art.scene(menuGame, "dock", time, -1); art.menu = false;
        float wx = 1000 + MathUtils.sin(time * 0.25f) * 120;
        art.barnaby(wx, 260, 1, MathUtils.cos(time * 0.25f) < 0, true, false);
        cam.position.set(960, 540, 0); cam.update();
        ui.sr.setProjectionMatrix(cam.combined); ui.batch.setProjectionMatrix(cam.combined);
    }

    /** Left-side darkening gradient (bg 92% -> 0). */
    void shade(float a0, float a1, float mid, float end) {
        ui.shapes();
        Color c0 = new Color(Theme.BG.r, Theme.BG.g, Theme.BG.b, a0), c1 = new Color(Theme.BG.r, Theme.BG.g, Theme.BG.b, a1 * 0.9f), c2 = new Color(Theme.BG.r, Theme.BG.g, Theme.BG.b, 0);
        ui.sr.rect(0, 0, 1920 * mid * 0.6f, 1080, c0, c1, c1, c0);
        ui.sr.rect(1920 * mid * 0.6f, 0, 1920 * (end - mid * 0.6f), 1080, c1, c2, c2, c1);
    }

    void logo(float y) {
        float x = Theme.SAFE_X;
        ui.text(ui.logoSmall, "THE MALADY OF THE", x + 5, y + 5, Theme.SECONDARY); ui.text(ui.logoSmall, "THE MALADY OF THE", x, y, Theme.TEXT);
        float f = save.reduceMotion ? 0 : MathUtils.sin(time * 1.2f) * 4;
        ui.text(ui.logo, "OORT CLOUD", x + 6, y - 50 + f - 6, Theme.SECONDARY); ui.text(ui.logo, "OORT CLOUD", x, y - 50 + f, Theme.ACCENT);
    }

    void drawTitle(boolean modalOpen) {
        menuScene();
        shade(0.92f, 0.72f, 0.6f, 0.62f);
        logo(1080 - 80);
        ui.text(ui.body, "A space pirate comedy in several bad decisions", Theme.SAFE_X, 1080 - 290, Theme.MUTED);
        ui.begin("title");
        if (modalOpen) { ui.confirm = false; ui.clicked = false; }
        float x = Theme.SAFE_X, y = 1080 - 470 - 88, w = 460;
        boolean has = save.hasGame();
        Adventure peek = null;
        if (has) {
            if (peekGame == null) { peekGame = new Adventure(Adventure.diffOf(save.game()), 1); peekGame.read(save.game()); }
            peek = peekGame;
            if (ui.button("continue", "Continue", peek.scenes.get(peek.scene).title.replace("Port Perihelion: ", ""), x, y, w, 88, Ui.HERO)) continueGame();
            y -= 64 + 8;
        }
        if (ui.button("new", "New Game", null, x, y, w, has ? 64 : 88, has ? Ui.LIST : Ui.HERO)) { modal = Modal.NEW_GAME; modalT = 0; ui.setFocus("modal", has ? 0 : 1); sfx.play("ui_open"); }
        y -= 64 + 8 + 32;
        if (ui.button("settings", "Settings", null, x, y, w, 64, Ui.LIST)) { settingsBack = Screen.TITLE; screen = Screen.SETTINGS; }
        y -= 72;
        if (ui.button("credits", "Credits", null, x, y, w, 64, Ui.LIST)) { settingsBack = Screen.TITLE; screen = Screen.CREDITS; }
        y -= 72 + 32;
        if (ui.button("quit", "Quit", null, x, y, w, 64, Ui.QUIT)) { modal = Modal.QUIT; modalT = 0; ui.setFocus("modal", 0); sfx.play("ui_open"); }
        ui.end();
        if (ui.back && !modalOpen) { modal = Modal.QUIT; modalT = 0; ui.setFocus("modal", 0); sfx.play("ui_open"); }
        if (peek != null) {
            float cw = 560, cx = 1920 - Theme.SAFE_X - cw, cy = 150;
            String id = peek.currentTodo();
            String body = id == null ? "Chapter One complete. The Oort Cloud is still sick." : "Current problem: " + peek.todoText.get(id) + ".";
            float bh = ui.height(ui.body, body, cw - 64);
            float ch = 28 + 30 + 52 + bh + 30 + 40 + 28;
            ui.panel(cx, cy, cw, ch, 1);
            int mins = (int) (peek.playTime / 60);
            ui.text(ui.caption, "LAST SAVE  ·  " + mins + " MIN" + (peek.diff == Adventure.Diff.MEGA ? "  ·  MEGA-MALADY" : ""), cx + 32, cy + ch - 28, Theme.MUTED);
            ui.text(ui.buttonBold, peek.scenes.get(peek.scene).title.replace("Port Perihelion: ", ""), cx + 32, cy + ch - 66, Theme.TEXT);
            ui.text(ui.body, body, cx + 32, cy + ch - 120, Theme.MUTED, 1, Align.left, cw - 64, true);
            float f = peek.todosDone() / (float) peek.todoOrder.size();
            ui.round(cx + 32, cy + 64, cw - 64, 10, 5, Theme.BG, 0.7f); ui.round(cx + 32, cy + 64, (cw - 64) * f, 10, 5, Theme.ACCENT, 1);
            ui.text(ui.caption, peek.todosDone() + " of " + peek.todoOrder.size() + " to-dos done", cx + 32, cy + 48, Theme.MUTED);
        }
        ui.text(ui.caption, "v0.1.0  ·  Chapter One: Port Perihelion", Theme.SAFE_X, Theme.SAFE_Y + 22, Theme.MUTED, 0.7f, Align.left, 0, false);
        ui.prompts(ui.keyboard ? "Enter" : "Click", "Select", "Esc", "Back");
    }
    Adventure peekGame;

    void drawPause(boolean modalOpen) {
        Adventure a = game;
        ui.rect(0, 0, 1920, 1080, Theme.BG, 0.65f);
        shade(0.92f, 0.72f, 0.6f, 0.62f);
        ui.text(ui.h1, "PAUSED", Theme.SAFE_X + 5, 1080 - 96 - 5, Theme.SECONDARY); ui.text(ui.h1, "PAUSED", Theme.SAFE_X, 1080 - 96, Theme.ACCENT);
        ui.text(ui.body, a.scenes.get(a.scene).title + (a.diff == Adventure.Diff.MEGA ? "  ·  Mega-Malady" : ""), Theme.SAFE_X + 4, 1080 - 210, Theme.MUTED);
        ui.begin("pause");
        if (modalOpen) { ui.confirm = false; ui.clicked = false; }
        float x = Theme.SAFE_X, y = 1080 - 330 - 88, w = 460;
        if (ui.button("resume", "Resume", null, x, y, w, 88, Ui.HERO)) { screen = Screen.PLAY; sfx.play("ui_close"); }
        y -= 72;
        if (ui.button("hint", "Ask M.O.T.H.E.R. for a hint", null, x, y, w + 60, 64, Ui.LIST)) { screen = Screen.PLAY; if (!a.busy()) Content.hint(a); }
        y -= 72;
        if (ui.button("save", "Save", null, x, y, w, 64, Ui.LIST)) { save.saveGame(a); toast("Game saved"); }
        y -= 72 + 32;
        if (ui.button("settings", "Settings", null, x, y, w, 64, Ui.LIST)) { settingsBack = Screen.PAUSE; screen = Screen.SETTINGS; }
        y -= 72 + 32;
        if (ui.button("quit", "Quit to Title", null, x, y, w, 64, Ui.QUIT)) { modal = Modal.QUIT_TITLE; modalT = 0; ui.setFocus("modal", 0); sfx.play("ui_open"); }
        ui.end();
        if (ui.back && !modalOpen) { screen = Screen.PLAY; sfx.play("ui_close"); }
        // M.O.T.H.E.R. panel
        float pw = 640, px = 1920 - Theme.SAFE_X - pw;
        float mh = ui.height(ui.body, "“" + motherLast + "”", pw - 64);
        float ph = 32 + 56 + 16 + mh + 32, py = 1080 - Theme.SAFE_Y - ph;
        ui.panel(px, py, pw, ph, 1);
        art.glow(px + 56, py + ph - 56, 34, Theme.DANGER, 1);
        ui.shapes(); ui.sr.setColor(Theme.DANGER); ui.sr.circle(px + 56, py + ph - 56, 20, 20); ui.sr.setColor(Theme.BG); ui.sr.circle(px + 56, py + ph - 56, 10, 16);
        ui.text(ui.bodyBold, "M.O.T.H.E.R.", px + 96, py + ph - 34, Theme.TEXT);
        ui.text(ui.caption, "SHIP AI  ·  HINTS USED: " + a.hintsUsed, px + 96, py + ph - 70, Theme.MUTED);
        ui.text(ui.body, "“" + motherLast + "”", px + 32, py + ph - 112, Theme.TEXT, 1, Align.left, pw - 64, true);
        // to-do list
        float lh = 32 + 40 + a.todoOrder.size() * 52 + 56 + 24, ly = py - 32 - lh;
        ui.panel(px, ly, pw, lh, 1);
        ui.text(ui.caption, "TO-DO", px + 32, ly + lh - 32, Theme.MUTED);
        float rowY = ly + lh - 84;
        for (String id : a.todoOrder) {
            boolean d = a.done(id);
            ui.round(px + 32, rowY - 26, 26, 26, 6, d ? Theme.SUCCESS : Theme.MUTED, d ? 1 : 0.6f);
            if (!d) ui.round(px + 34, rowY - 24, 22, 22, 5, Theme.SURFACE, 1);
            ui.text(ui.body, a.todoText.get(id), px + 76, rowY, d ? Theme.MUTED : Theme.TEXT, d ? 0.7f : 1, Align.left, pw - 110, false);
            if (d) ui.rect(px + 76, rowY - 14, ui.width(ui.body, a.todoText.get(id)), 2, Theme.MUTED, 0.7f);
            rowY -= 52;
        }
        ui.text(ui.caption, "Deaths: " + a.deaths + "  (all rewound for free)", px + 32, ly + 44, Theme.MUTED);
        ui.prompts(ui.keyboard ? "Enter" : "Click", "Select", "Esc", "Resume");
    }

    static final String[] TABS = {"Game", "Video", "Audio", "Controls", "Accessibility"};
    String[] desc = new String[12];

    void drawSettings(boolean modalOpen) {
        ui.text(ui.h1, "SETTINGS", Theme.SAFE_X + 5, 1080 - 80 - 5, Theme.SECONDARY); ui.text(ui.h1, "SETTINGS", Theme.SAFE_X, 1080 - 80, Theme.ACCENT);
        float tx = Theme.SAFE_X, ty = 1080 - 256;
        tx += ui.key("Q", tx, ty + 28, Theme.MUTED) + 8;
        for (int i = 0; i < TABS.length; i++) { if (ui.tab("tab" + i, TABS[i], i == settingsTab, tx, ty, 56)) { settingsTab = i; ui.setFocus("settings" + i, 0); } tx += ui.lastTabW + 8; }
        ui.key("E", tx + 8, ty + 28, Theme.MUTED);
        if (ui.tabPrev) { settingsTab = (settingsTab + TABS.length - 1) % TABS.length; sfx.play("ui_toggle"); }
        if (ui.tabNext) { settingsTab = (settingsTab + 1) % TABS.length; sfx.play("ui_toggle"); }
        ui.begin("settings" + settingsTab);
        if (modalOpen) { ui.confirm = false; ui.clicked = false; }
        float x = Theme.SAFE_X, y = 1080 - 296 - 72, w = 1100, h = 72, gap = 80;
        int r = 0;
        switch (settingsTab) {
            case 0:
                int d = ui.stepper("diff", "Difficulty for new games", save.megaDefault ? 1 : 0, new String[]{"Casual", "Mega-Malady"}, x, y, w, h);
                save.megaDefault = d == 1; desc[r++] = d == 1 ? "Mega-Malady: more puzzles, longer solutions, and M.O.T.H.E.R. is less helpful. Picked when you start a new game." : "Casual: fewer steps and a lamp that comes with a bulb. Picked when you start a new game."; y -= gap;
                save.textSpeed = ui.slider("tspeed", "Text speed", save.textSpeed, 0.5f, 2f, 0.05f, x, y, w, h, "%.0f%%");
                desc[r++] = "How long each line stays on screen. You can always click or press Space to skip a line."; y -= gap;
                save.deaths = ui.toggle("deaths", "Death jokes, then free rewind", save.deaths, x, y, w, h);
                desc[r++] = "Some clicks kill Barnaby. You get a joke, then the game rewinds to just before it. Turn off to have him refuse instead."; y -= gap;
                save.highlight = ui.toggle("hl", "Always highlight clickable things", save.highlight, x, y, w, h);
                desc[r++] = "Shows a dot and a name on everything you can click. Holding Tab does the same thing for a moment."; y -= gap;
                save.blips = ui.toggle("blips", "Talking blips", save.blips, x, y, w, h);
                desc[r++] = "Characters make little voice blips while they talk. Each one has its own pitch."; y -= gap;
                save.reduceMotion = ui.toggle("rm", "Reduce motion", save.reduceMotion, x, y, w, h);
                desc[r++] = "Turns off screen shake, camera drift and menu slide animations.";
                break;
            case 1:
                boolean fs = ui.toggle("fs", "Fullscreen", save.fullscreen, x, y, w, h); if (fs != save.fullscreen) { save.fullscreen = fs; applyVideo(); }
                desc[r++] = "Switch between fullscreen and a window. F11 does this too."; y -= gap;
                boolean vs = ui.toggle("vsync", "VSync", save.vsync, x, y, w, h); if (vs != save.vsync) { save.vsync = vs; applyVideo(); }
                desc[r++] = "Matches the frame rate to your monitor to stop tearing.";
                break;
            case 2:
                save.master = ui.slider("master", "Master volume", save.master, 0, 1, 0.05f, x, y, w, h, "%.0f%%"); desc[r++] = "Everything at once."; y -= gap;
                save.music = ui.slider("music", "Music", save.music, 0, 1, 0.05f, x, y, w, h, "%.0f%%"); desc[r++] = "The lounge music. It's elevator music. On purpose."; y -= gap;
                save.sfx = ui.slider("sfx", "Sound effects", save.sfx, 0, 1, 0.05f, x, y, w, h, "%.0f%%"); desc[r++] = "Footsteps, rimshots, sad trombones."; y -= gap;
                save.ui = ui.slider("uivol", "Menu sounds", save.ui, 0, 1, 0.05f, x, y, w, h, "%.0f%%"); desc[r++] = "The clicks and blips in menus.";
                break;
            case 3:
                String[][] keys = {{"Walk / use", "Left click"}, {"Look at", "Right click"}, {"Ask for a hint", "H"}, {"Ask Gordon", "G"},
                        {"Show everything clickable", "Hold Tab"}, {"Skip a line", "Space or click"}, {"Pick a dialogue line", "1-9 or click"}, {"Pause", "Esc"}};
                for (String[] k : keys) { ui.info("k" + r, k[0], k[1], x, y, w, 64); desc[r++] = "Controls can't be rebound yet."; y -= 72; }
                break;
            case 4:
                int ts = ui.stepper("tsize", "Speech text size", save.textSize >= 1.45f ? 2 : save.textSize >= 1.2f ? 1 : 0, new String[]{"100%", "125%", "150%"}, x, y, w, h);
                save.textSize = ts == 2 ? 1.5f : ts == 1 ? 1.25f : 1f; desc[r++] = "Makes what characters say bigger."; y -= gap;
                save.names = ui.toggle("names", "Show who is talking", save.names, x, y, w, h); desc[r++] = "Puts the speaker's name above each line."; y -= gap;
                save.reduceMotion = ui.toggle("rm2", "Reduce motion", save.reduceMotion, x, y, w, h); desc[r++] = "Turns off screen shake, camera drift and menu slide animations.";
                break;
        }
        ui.end();
        if (game != null) { game.textSpeed = save.textSpeed; game.deathsOn = save.deaths; }
        int f = Math.min(ui.focusBy.get("settings" + settingsTab, 0), Math.max(0, r - 1));
        if (r > 0 && desc[f] != null) {
            float dh = ui.height(ui.body, desc[f], w - 64) + 48;
            ui.panel(Theme.SAFE_X, Theme.SAFE_Y + 76, w, dh, 1);
            ui.text(ui.body, desc[f], Theme.SAFE_X + 32, Theme.SAFE_Y + 76 + dh - 24, Theme.MUTED, 1, Align.left, w - 64, true);
        }
        if (ui.back && !modalOpen) { save.store(); screen = settingsBack; sfx.play("ui_back"); }
        if (lClick || kLeft || kRight || kConfirm) save.store();
        ui.prompts(ui.keyboard ? "Enter" : "Click", "Change", "Q/E", "Tabs", "Esc", "Back");
    }

    void drawCredits(boolean modalOpen) {
        ui.text(ui.h1, "CREDITS", Theme.SAFE_X + 5, 1080 - 80 - 5, Theme.SECONDARY); ui.text(ui.h1, "CREDITS", Theme.SAFE_X, 1080 - 80, Theme.ACCENT);
        String[] l = {"Made by Sam (saedarm) as a love letter to The Curse of Monkey Island.",
                "Barnaby Spacklethorpe ............ himself",
                "Gordon ............ a head in a jar",
                "M.O.T.H.E.R. ............ your ship, unfortunately",
                "Art: placeholder shapes, drawn in code until real art shows up.",
                "Sound and music: synthesized by tools/make_sfx.py. Yes, it's elevator music.",
                "Fonts: Bangers and Poppins (SIL Open Font License).",
                "Built with libGDX."};
        float y = 1080 - 300;
        for (String s : l) { ui.text(ui.body, s, Theme.SAFE_X, y, Theme.TEXT, 1, Align.left, 1300, false); y -= 56; }
        ui.begin("credits");
        if (modalOpen) { ui.confirm = false; ui.clicked = false; }
        if (ui.button("back", "Back", null, Theme.SAFE_X, Theme.SAFE_Y + 80, 320, 64, Ui.LIST) || (ui.back && !modalOpen)) { screen = settingsBack; sfx.play("ui_back"); }
        ui.end();
        ui.prompts(ui.keyboard ? "Enter" : "Click", "Select", "Esc", "Back");
    }

    // ================= modals =================

    void drawModal(float dt) {
        modalT = Math.min(1, modalT + dt / 0.18f);
        float k = save.reduceMotion ? 1 : new com.badlogic.gdx.math.Interpolation.SwingOut(1.2f).apply(modalT);
        ui.rect(0, 0, 1920, 1080, Theme.BG, 0.65f * Math.min(1, modalT * 2));
        String title, body; String[] buttons; int[] styles;
        boolean has = save.hasGame();
        switch (modal) {
            case QUIT: title = "ABANDON SHIP?"; body = "Anything you haven't saved drifts off into the Oort Cloud forever. So does Gordon, probably. He'll be fine. He's a head.";
                buttons = new String[]{"Stay Aboard", "Quit Game"}; styles = new int[]{Ui.SECONDARY, Ui.DANGER}; break;
            case QUIT_TITLE: title = "BACK TO THE TITLE?"; body = "Your game saves first, so nothing is lost. Except some dignity, which was never saved anyway.";
                buttons = new String[]{"Stay", "Save and Quit"}; styles = new int[]{Ui.SECONDARY, Ui.DANGER}; break;
            case NEW_GAME: title = "NEW GAME"; body = "Casual: fewer steps, friendlier hints.\nMega-Malady: more puzzles, longer solutions, and M.O.T.H.E.R. is less helpful." + (has ? "\nThis replaces your current save." : "");
                buttons = new String[]{"Cancel", "Casual", "Mega-Malady"}; styles = new int[]{Ui.SECONDARY, Ui.HERO, has ? Ui.DANGER : Ui.HERO}; break;
            default: title = "END OF CHAPTER ONE"; body = "Crew cured. Harbormaster thawed. Chart acquired. The Oort Cloud is still sick, and Chapter Two doesn't exist yet."
                    + "\nTime: " + (int) (game.playTime / 60) + " min   ·   Deaths: " + game.deaths + "   ·   Hints: " + game.hintsUsed;
                buttons = new String[]{"Keep Exploring", "Back to Title"}; styles = new int[]{Ui.SECONDARY, Ui.HERO}; break;
        }
        float w = modal == Modal.NEW_GAME || modal == Modal.END ? 880 : 760;
        float bh = ui.height(ui.body, body, w - 96);
        float h = 48 + 64 + 24 + bh + 40 + 72 + 48;
        float x = 960 - w * k / 2, y = 540 - h * k / 2;
        ui.batch.flush();
        ui.panel(x, y, w * k, h * k, Math.min(1, modalT * 2));
        if (modalT < 0.6f) return;
        ui.text(ui.h2, title, x + 48 + 4, y + h - 48 - 4, Theme.SECONDARY); ui.text(ui.h2, title, x + 48, y + h - 48, Theme.ACCENT);
        ui.text(ui.body, body, x + 48, y + h - 48 - 64 - 24, Theme.TEXT, 1, Align.left, w - 96, true);
        ui.begin("modal");
        float bx = x + w - 48;
        int pressed = -1;
        float[] bws = new float[buttons.length];
        for (int i = 0; i < buttons.length; i++) bws[i] = Math.max(200, ui.width(ui.buttonBold, buttons[i]) + 64);
        float total = 0; for (float bw : bws) total += bw + 16;
        bx -= total - 16;
        for (int i = 0; i < buttons.length; i++) {
            if (ui.button("m" + modal + i, buttons[i], null, bx, y + 48, bws[i], 72, styles[i])) pressed = i;
            bx += bws[i] + 16;
        }
        ui.left = false; ui.right = false;
        if (kLeft) { ui.focusBy.put("modal", Math.max(0, ui.focus - 1)); }
        else if (kRight) { ui.focusBy.put("modal", Math.min(buttons.length - 1, ui.focus + 1)); }
        ui.end();
        if (kLeft || kRight) sfx.play("ui_move");
        if (ui.back && modal != Modal.END) pressed = 0;
        if (pressed < 0) return;
        Modal m = modal; modal = Modal.NONE;
        switch (m) {
            case QUIT: if (pressed == 1) { if (game != null && screen != Screen.TITLE) save.saveGame(game); Gdx.app.exit(); } else sfx.play("ui_back"); break;
            case QUIT_TITLE: if (pressed == 1) { save.saveGame(game); peekGame = null; screen = Screen.TITLE; sfx.music(false); } break;
            case NEW_GAME: if (pressed == 1) { peekGame = null; newGame(Adventure.Diff.CASUAL); } else if (pressed == 2) { peekGame = null; newGame(Adventure.Diff.MEGA); } break;
            case END: if (pressed == 1) { save.saveGame(game); peekGame = null; screen = Screen.TITLE; sfx.music(false); } break;
            default: break;
        }
    }

    @Override public void dispose() { if (game != null && screen != Screen.TITLE) save.saveGame(game); save.store(); sfx.dispose(); ui.dispose(); }
}
