package com.saedarm.malady;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.utils.ObjectLongMap;
import com.badlogic.gdx.utils.ObjectMap;

/** Loads every wav, plays with pan + throttle, crossfades the two music loops. Survives having no audio device. */
public final class Sfx {
    static final String[] NAMES = {"ui_move", "ui_select", "ui_back", "ui_error", "ui_toggle", "ui_slider", "ui_open", "ui_close",
            "ui_reward", "step", "pickup", "use", "fail", "todo", "death", "rewind", "insult_ok", "insult_bad", "vend", "thaw",
            "hint", "learn", "battle_win", "battle_lose", "end", "blip"};
    final ObjectMap<String, Sound> sounds = new ObjectMap<>();
    final ObjectLongMap<String> last = new ObjectLongMap<>();
    Music menu, game; float menuVol, gameVol; boolean wantGame;
    final Save save;

    public Sfx(Save save) {
        this.save = save;
        try {
            for (String n : NAMES) sounds.put(n, Gdx.audio.newSound(Gdx.files.internal("sfx/" + n + ".wav")));
            menu = Gdx.audio.newMusic(Gdx.files.internal("music/menu.wav"));
            game = Gdx.audio.newMusic(Gdx.files.internal("music/game.wav"));
            menu.setLooping(true); game.setLooping(true);
            menu.setVolume(0); game.setVolume(0);
            menu.play(); game.play();
        } catch (Throwable t) {
            Gdx.app.log("sfx", "no audio: " + t.getMessage());
        }
    }

    /** UI sounds use the UI slider; everything else uses SFX. */
    public void play(String name) { play(name, 1, 1, 0); }

    public void play(String name, float vol, float pitch, float pan) {
        Sound s = sounds.get(name);
        if (s == null) return;
        long now = System.currentTimeMillis();
        if (now - last.get(name, 0) < 40) return; // no machine-gunning
        last.put(name, now);
        float bus = name.startsWith("ui_") ? save.ui : save.sfx;
        if (name.equals("ui_move")) pitch *= 0.97f + (float) Math.random() * 0.06f;
        try { s.play(vol * bus * save.master, pitch, pan); } catch (Throwable ignored) {}
    }

    public void music(boolean gameplay) { wantGame = gameplay; }

    public void update(float dt, boolean duck) {
        if (menu == null) return;
        float target = save.music * save.master * (duck ? 0.7f : 1f);
        float k = Math.min(1, dt * 1.2f);
        menuVol += ((wantGame ? 0 : target) - menuVol) * k;
        gameVol += ((wantGame ? target : 0) - gameVol) * k;
        try { menu.setVolume(menuVol); game.setVolume(gameVol); } catch (Throwable ignored) {}
    }

    public void dispose() {
        for (Sound s : sounds.values()) s.dispose();
        if (menu != null) { menu.dispose(); game.dispose(); }
    }
}
