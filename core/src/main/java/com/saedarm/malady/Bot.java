package com.saedarm.malady;

import java.util.*;

/**
 * Plays the game through the same calls the mouse uses.
 * WALKTHROUGH follows the intended solution (used by --autoplay and Sim).
 * RANDOM clicks anything it can see, like a confused player; skill 0..1 = how often
 * it picks a known-good comeback in duels instead of guessing.
 */
public final class Bot {
    public enum Mode { WALKTHROUGH, RANDOM }

    final Mode mode; final float skill; final Random rng;
    final List<String[]> steps = new ArrayList<>();
    int step; int repeats;
    public int actions;

    public Bot(Mode mode, float skill, long seed, Adventure a) {
        this.mode = mode; this.skill = skill; this.rng = new Random(seed);
        if (mode == Mode.WALKTHROUGH) script(a.diff == Adventure.Diff.MEGA);
    }

    void script(boolean mega) {
        add("L couch"); add("L ship_out");
        add("L dock_market");
        add("I doubloon zib"); add("L junk"); add("L market_dock");
        add("L dock_cantina");
        if (mega) { add("L exitsign"); add("C lamp_empty bulb"); }
        add("I spork salt"); add("DUEL salt"); add("L cantina_out");
        add("L dock_ship");
        add("I lamp jar"); add("L ship_out");
        add("G"); add("L dock_cantina");
        add("T dolores Gordon says"); add("L cantina_out");
        add("L vend"); add("I lamp harbor"); add("L dock_ship");
        add("I cure crew");
    }
    void add(String s) { steps.add(s.split(" ", 3)); }

    public boolean finished(Adventure a) { return a.ended || (mode == Mode.WALKTHROUGH && step >= steps.size()); }

    /** Do at most one thing. fast = skip speech instantly (Sim); otherwise let lines play (autoplay). */
    public void update(Adventure a, boolean fast) {
        if (a.ended) return;
        if (a.line != null || !a.lines.isEmpty()) { if (fast) a.skipLine(); return; }
        if (a.battle != null && a.battle.insult >= 0) { duel(a); return; }
        if (!a.choices.isEmpty()) { talk(a); return; }
        if (a.busy()) return;
        actions++;
        if (mode == Mode.RANDOM) { random(a); return; }
        if (step >= steps.size()) return;
        String[] s = steps.get(step);
        switch (s[0]) {
            case "L": clickHot(a, s[1], 0); step++; break;
            case "I": a.holdItem(s[1]); clickHot(a, s[2], 0); step++; break;
            case "C": a.combine(s[1], s[2]); step++; break;
            case "G": Content.gordonTalk(a); step++; break;
            case "T": clickHot(a, s[1], 0); break; // step advances when the choice is picked
            case "DUEL":
                if (a.comebacks.size() >= Content.INSULTS.length || repeats > 20) { step++; repeats = 0; break; }
                repeats++; clickHot(a, s[1], 0); break;
            default: step++;
        }
    }

    void clickHot(Adventure a, String id, int button) {
        for (Adventure.Hot h : a.hots) if (h.id.equals(id)) {
            if (!h.scene.equals(a.scene)) throw new IllegalStateException("bot: " + id + " is not in scene " + a.scene);
            a.click(h.x + h.w / 2, h.y + h.h / 2, button);
            return;
        }
        throw new IllegalStateException("bot: no hotspot " + id);
    }

    void duel(Adventure a) {
        List<Integer> known = new ArrayList<>(a.comebacks);
        int idx = known.indexOf(a.battle.insult);
        boolean good = mode == Mode.WALKTHROUGH || rng.nextFloat() < skill;
        if (idx >= 0 && good) a.choose(idx);
        else a.choose(rng.nextInt(known.size() + 2));
    }

    void talk(Adventure a) {
        if (mode == Mode.WALKTHROUGH && step < steps.size() && steps.get(step)[0].equals("T")) {
            String want = steps.get(step)[2];
            for (int i = 0; i < a.choices.size(); i++)
                if (a.choices.get(i).text.startsWith(want)) { a.choose(i); step++; return; }
        }
        // anything else: random choice, or the last ("bye") one in walkthrough mode
        a.choose(mode == Mode.WALKTHROUGH ? a.choices.size() - 1 : rng.nextInt(a.choices.size()));
    }

    void random(Adventure a) {
        if (a.scene.equals("starmap")) {
            if (rng.nextInt(3) == 0) Content.travel(a, rng.nextInt(Content.PLANETS.length)); else Content.leaveMap(a);
            return;
        }
        int r = rng.nextInt(10);
        if (r == 0 && a.is("thawed")) { Content.gordonTalk(a); return; }
        if (r == 1 && a.inv.size() >= 2) { a.combine(a.inv.get(rng.nextInt(a.inv.size())), a.inv.get(rng.nextInt(a.inv.size()))); return; }
        List<Adventure.Hot> vis = new ArrayList<>();
        for (Adventure.Hot h : a.hots) if (h.scene.equals(a.scene) && h.visible.test(a)) vis.add(h);
        if (vis.isEmpty()) return;
        Adventure.Hot h = vis.get(rng.nextInt(vis.size()));
        if (r <= 4 && !a.inv.isEmpty()) a.holdItem(a.inv.get(rng.nextInt(a.inv.size())));
        a.click(h.x + h.w / 2, h.y + h.h / 2, r == 9 ? 1 : 0);
    }
}
