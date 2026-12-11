package com.saedarm.malady.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import com.saedarm.malady.Malady;

/**
 * Desktop launcher.
 *   --solo                 straight into a new game
 *   --mega                 use Mega-Malady difficulty for --solo / --autoplay
 *   --autoplay             a bot plays the walkthrough
 *   --screen NAME          start on: title settings credits quit newgame pause dock hud market cantina starmap end
 *   --shot FILE SECONDS    save a screenshot after SECONDS, then exit
 *   --size WxH             window size (default 1600x900)
 *   --mouse X,Y            pin the mouse (1920x1080 units) for screenshots
 */
public final class Launcher {
    public static void main(String[] args) {
        Malady g = new Malady();
        int w = 1600, h = 900;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--solo": g.solo = true; break;
                case "--mega": g.mega = true; break;
                case "--autoplay": g.autoplay = true; break;
                case "--screen": g.startScreen = args[++i]; break;
                case "--shot": g.shotFile = args[++i]; g.shotSeconds = Float.parseFloat(args[++i]); break;
                case "--size": { String[] p = args[++i].split("x"); w = Integer.parseInt(p[0]); h = Integer.parseInt(p[1]); break; }
                case "--mouse": { String[] p = args[++i].split(","); g.forceMx = Float.parseFloat(p[0]); g.forceMy = Float.parseFloat(p[1]); break; }
                default: break;
            }
        }
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setTitle("The Malady of the Oort Cloud");
        c.setWindowedMode(w, h);
        c.setHdpiMode(HdpiMode.Pixels);
        c.useVsync(true);
        c.setForegroundFPS(120);
        c.setWindowSizeLimits(960, 540, -1, -1);
        new Lwjgl3Application(g, c);
    }
}
