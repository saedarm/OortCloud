package com.saedarm.malady;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** Settings and the single save slot, in libGDX Preferences. Everything saves immediately. */
public final class Save {
    final Preferences p;
    public float master, music, sfx, ui, textSpeed, textSize;
    public boolean fullscreen, vsync, highlight, deaths, reduceMotion, blips, names, megaDefault;

    public Save() {
        p = Gdx.app.getPreferences("malady-oort-cloud");
        master = p.getFloat("master", 0.8f); music = p.getFloat("music", 0.6f); sfx = p.getFloat("sfx", 0.8f); ui = p.getFloat("ui", 0.7f);
        textSpeed = p.getFloat("textSpeed", 1f); textSize = p.getFloat("textSize", 1f);
        fullscreen = p.getBoolean("fullscreen", false); vsync = p.getBoolean("vsync", true);
        highlight = p.getBoolean("highlight", false); deaths = p.getBoolean("deaths", true);
        reduceMotion = p.getBoolean("reduceMotion", false); blips = p.getBoolean("blips", true);
        names = p.getBoolean("names", true); megaDefault = p.getBoolean("mega", false);
    }

    public void store() {
        p.putFloat("master", master); p.putFloat("music", music); p.putFloat("sfx", sfx); p.putFloat("ui", ui);
        p.putFloat("textSpeed", textSpeed); p.putFloat("textSize", textSize);
        p.putBoolean("fullscreen", fullscreen); p.putBoolean("vsync", vsync); p.putBoolean("highlight", highlight);
        p.putBoolean("deaths", deaths); p.putBoolean("reduceMotion", reduceMotion); p.putBoolean("blips", blips);
        p.putBoolean("names", names); p.putBoolean("mega", megaDefault);
        p.flush();
    }

    public boolean hasGame() { return p.getString("game", "").length() > 0; }
    public String game() { return p.getString("game", ""); }
    public void saveGame(Adventure a) { p.putString("game", a.write()); p.flush(); }
    public void clearGame() { p.remove("game"); p.flush(); }
}
