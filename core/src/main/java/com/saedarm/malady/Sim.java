package com.saedarm.malady;

import java.util.*;

/**
 * Headless check that Chapter 1 can be finished.
 *   ./gradlew core:sim -Pruns=200
 * 1) The walkthrough bot must finish on both difficulties for every seed, with zero deaths.
 * 2) Random-clicking bots show how long a confused player takes and how often they die.
 * 3) Save/load round trip mid-game must reproduce the same state.
 */
public final class Sim {
    public static void main(String[] args) {
        int runs = args.length > 0 ? Integer.parseInt(args[0]) : 200;
        boolean ok = true;
        for (Adventure.Diff d : Adventure.Diff.values()) {
            int fin = 0, deaths = 0; long ticks = 0; int duels = 0;
            for (int s = 0; s < runs; s++) {
                Adventure a = new Adventure(d, s);
                Bot b = new Bot(Bot.Mode.WALKTHROUGH, 1f, s, a);
                int t = run(a, b, 200_000);
                if (a.ended) { fin++; ticks += t; }
                deaths += a.deaths;
                duels += b.actions;
            }
            System.out.printf("walkthrough %-6s finished %d/%d  avg %.1f min of walking/talking  deaths %d  avg bot actions %.1f%n",
                    d, fin, runs, fin == 0 ? 0 : ticks / (float) fin * Adventure.DT / 60f, deaths, duels / (float) runs);
            ok &= fin == runs && deaths == 0;
        }
        for (float skill : new float[]{0.2f, 0.8f}) for (Adventure.Diff d : Adventure.Diff.values()) {
            int fin = 0, deaths = 0; List<Integer> acts = new ArrayList<>();
            int n = Math.max(20, runs / 4);
            for (int s = 0; s < n; s++) {
                Adventure a = new Adventure(d, 1000 + s);
                Bot b = new Bot(Bot.Mode.RANDOM, skill, 1000 + s, a);
                run(a, b, 3_000_000);
                if (a.ended) { fin++; acts.add(b.actions); }
                deaths += a.deaths;
            }
            Collections.sort(acts);
            System.out.printf("random  skill %.1f %-6s finished %d/%d  median clicks %s  avg deaths %.1f%n",
                    skill, d, fin, n, acts.isEmpty() ? "-" : acts.get(acts.size() / 2), deaths / (float) n);
        }
        // save / load round trip
        Adventure a = new Adventure(Adventure.Diff.MEGA, 7);
        Bot b = new Bot(Bot.Mode.WALKTHROUGH, 1f, 7, a);
        for (int i = 0; i < 20_000 && b.step < 12; i++) { b.update(a, true); a.tick(); }
        String s1 = a.write();
        Adventure c = new Adventure(Adventure.Diff.MEGA, 99);
        c.read(s1);
        boolean same = s1.equals(c.write());
        System.out.println("save/load round trip: " + (same ? "ok" : "MISMATCH"));
        ok &= same;
        if (!ok) { System.out.println("FAILED"); System.exit(1); }
    }

    static int run(Adventure a, Bot b, int maxTicks) {
        int t = 0;
        for (; t < maxTicks && !a.ended; t++) {
            b.update(a, true);
            a.tick();
            a.events.clear();
        }
        // let the ending lines play out
        return t;
    }
}
