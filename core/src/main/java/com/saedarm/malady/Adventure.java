package com.saedarm.malady;

import java.util.*;

/**
 * Headless adventure rules. No libGDX imports: it never draws or plays sound.
 * Scene coordinates are 1920x1080 (y up, 0 = bottom). Everything that happens
 * is appended to {@link #events}; the screen turns those into sound and effects.
 * The content (scenes, hotspots, puzzles, jokes) lives in {@link Content}.
 */
public final class Adventure {
    // ---- feel constants ----
    public static final float DT = 1 / 60f;
    public static final float WALK_SPEED = 430f;      // px per second at the front of the floor
    public static final float LINE_BASE = 1.1f;       // seconds every line stays up
    public static final float LINE_PER_CHAR = 0.05f; // plus this per character (at 100% text speed)
    public static final float ARRIVE = 8f;            // px: close enough to the walk-to point
    public static final int MAX_INV = 8;

    // ---- event types ----
    public static final int E_SAY = 1, E_PICKUP = 2, E_DROP = 3, E_TODO = 4, E_SCENE = 5, E_DEATH = 6,
            E_REWIND = 7, E_INSULT_OK = 8, E_INSULT_BAD = 9, E_BATTLE_WIN = 10, E_BATTLE_LOSE = 11,
            E_VEND = 12, E_THAW = 13, E_FAIL = 14, E_END = 15, E_USE = 16, E_HINT = 17, E_LEARN = 18;

    public static final class Event {
        public final int type, a; public final float x, y, z;
        Event(int type, int a, float x, float y, float z) { this.type = type; this.a = a; this.x = x; this.y = y; this.z = z; }
    }

    public enum Diff { CASUAL, MEGA }

    // ---- content hooks (filled by Content) ----
    public interface Act { void run(Adventure a); }
    public interface Txt { String get(Adventure a); }
    public interface Cond { boolean test(Adventure a); }
    public interface UseItem { boolean run(Adventure a, String item); } // false = default "that won't work"

    public static final class Hot {
        public String id, scene, name; public float x, y, w, h, wx, wy; public boolean exit;
        public Cond visible = a -> true;
        public Txt left = a -> "Use", right = a -> "Look at";
        public Act onLeft = a -> {}, onRight = a -> {};
        public UseItem onItem = (a, i) -> false;
        public int speaker = -1; // who talks from this spot (for speech bubbles)
        public boolean contains(float px, float py) { return px >= x && px <= x + w && py >= y && py <= y + h; }
    }

    public static final class Scene {
        public String id, title; public float floorLo, floorHi, minX, maxX;
        public float startX, startY;
    }

    public static final class Choice {
        public final String text; public final Act act;
        public Choice(String text, Act act) { this.text = text; this.act = act; }
    }

    public static final class Line {
        public final int who; public final String text; public float t;
        Line(int who, String text, float t) { this.who = who; this.text = text; this.t = t; }
    }

    /** Insult battle state (rhyming comebacks, CMI style). */
    public static final class Battle {
        public int opponent;            // speaker id
        public int winsNeeded, maxLosses, wins, losses;
        public int insult = -1;         // index into Content.INSULTS
        public boolean teaches;         // Old Salt tells you the right comeback when you miss
        public Act onWin, onLose;
        public final List<Integer> order = new ArrayList<>();
    }

    // ---- state ----
    public final Diff diff;
    public final Map<String, Scene> scenes = new LinkedHashMap<>();
    public final List<Hot> hots = new ArrayList<>();
    public String scene;
    public float px, py, tx, ty;
    public boolean walking, facingLeft;
    public Hot pendingHot; public int pendingButton; public String pendingItem;
    public final List<String> inv = new ArrayList<>();
    public final Set<String> flags = new HashSet<>();
    public final Set<Integer> comebacks = new TreeSet<>();
    public final List<String> todoOrder = new ArrayList<>();
    public final Map<String, String> todoText = new HashMap<>();
    public final ArrayDeque<Line> lines = new ArrayDeque<>();
    public Line line;
    public List<Choice> choices = Collections.emptyList();
    public Battle battle;
    public String held;           // item on the cursor
    public int deaths, hintsUsed;
    public float textSpeed = 1f;  // 0.5..2 (higher = faster)
    public boolean deathsOn = true;
    public boolean ended;
    public float playTime;
    String rewindSnap; boolean rewindPending;
    public final Random rng;
    public final List<Event> events = new ArrayList<>();

    public Adventure(Diff diff, long seed) {
        this.diff = diff;
        this.rng = new Random(seed);
        Content.build(this);
    }

    // ================= public input API =================

    /** Click in scene coords. button 0 = left (main verb), 1 = right (look). */
    public void click(float x, float y, int button) {
        if (ended) return;
        if (line != null || !lines.isEmpty()) { skipLine(); return; }
        if (!choices.isEmpty() || battle != null) return;
        Hot h = hotAt(x, y);
        if (h == null) {
            if (held != null && button == 1) { held = null; return; }
            Scene s = scenes.get(scene);
            walkTo(clampX(s, x), clampY(s, y));
            pendingHot = null;
            return;
        }
        pendingHot = h; pendingButton = button; pendingItem = held;
        if (button == 1 && held == null) { runPending(); return; } // looking never needs a walk
        walkTo(h.wx, h.wy);
        if (!walking) runPending();
    }

    /** Pick up (or put back) an inventory item onto the cursor. */
    public void holdItem(String item) {
        if (line != null || battle != null || !choices.isEmpty()) return;
        held = item.equals(held) ? null : item;
    }

    /** Use one inventory item on another. */
    public void combine(String a, String b) {
        held = null;
        if (!Content.combine(this, a, b)) fail();
    }

    public void choose(int i) {
        if (line != null || !lines.isEmpty()) { skipLine(); return; }
        if (battle != null && battle.insult >= 0) { answer(i); return; }
        if (i < 0 || i >= choices.size()) return;
        Choice c = choices.get(i);
        choices = Collections.emptyList();
        c.act.run(this);
    }

    public void skipLine() { if (line != null) line.t = 0; }

    public boolean busy() { return walking || line != null || !lines.isEmpty() || !choices.isEmpty() || battle != null || rewindPending; }

    public Hot hotAt(float x, float y) {
        for (int i = hots.size() - 1; i >= 0; i--) {
            Hot h = hots.get(i);
            if (h.scene.equals(scene) && h.visible.test(this) && h.contains(x, y)) return h;
        }
        return null;
    }

    public String verb(Hot h, int button) {
        if (held != null && button == 0) return "Use " + Content.itemName(held) + " on " + h.name;
        if (held != null) return "Put the " + Content.itemName(held) + " away";
        return button == 0 ? h.left.get(this) : h.right.get(this);
    }

    // ================= tick =================

    public void tick() {
        float dt = DT;
        if (!ended) playTime += dt;
        if (walking) {
            Scene s = scenes.get(scene);
            float depth = 0.55f + 0.45f * (s.floorHi - py) / Math.max(1, s.floorHi - s.floorLo);
            float step = WALK_SPEED * depth * dt;
            float dx = tx - px, dy = ty - py, d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d <= Math.max(step, ARRIVE)) { px = tx; py = ty; walking = false; runPending(); }
            else { px += dx / d * step; py += dy / d * step; if (Math.abs(dx) > 2) facingLeft = dx < 0; }
        }
        if (line == null && !lines.isEmpty()) {
            line = lines.poll();
            emit(E_SAY, line.who, 0, 0, 0);
        }
        if (line != null) {
            line.t -= dt;
            if (line.t <= 0) line = null;
        }
        if (line == null && lines.isEmpty()) {
            if (rewindPending) { rewindPending = false; read(rewindSnap); emit(E_REWIND, 0, 0, 0, 0); }
            if (battle != null && battle.insult < 0) nextInsult();
        }
    }

    // ================= helpers used by Content =================

    public void say(int who, String text) {
        float t = (LINE_BASE + LINE_PER_CHAR * text.length()) / Math.max(0.25f, textSpeed);
        lines.add(new Line(who, text, t));
    }

    public void barnaby(String text) { say(Content.BARNABY, text); }

    public void give(String item) {
        if (!inv.contains(item)) { inv.add(item); emit(E_PICKUP, inv.size() - 1, 0, 0, 0); }
    }

    public void take(String item) { inv.remove(item); if (item.equals(held)) held = null; }
    public boolean has(String item) { return inv.contains(item); }
    public boolean is(String flag) { return flags.contains(flag); }
    public void set(String flag) { flags.add(flag); }

    public void todo(String id, String text) { if (!todoOrder.contains(id)) { todoOrder.add(id); todoText.put(id, text); } }
    public boolean done(String id) { return flags.contains("todo:" + id); }
    public void complete(String id) {
        if (flags.add("todo:" + id)) emit(E_TODO, todoOrder.indexOf(id), 0, 0, 0);
    }
    public String currentTodo() {
        for (String id : todoOrder) if (!done(id)) return id;
        return null;
    }
    public int todosDone() { int n = 0; for (String id : todoOrder) if (done(id)) n++; return n; }

    public void goTo(String sceneId, float x, float y) {
        scene = sceneId; px = x; py = y; tx = x; ty = y; walking = false; pendingHot = null; held = null;
        set("visited:" + sceneId);
        emit(E_SCENE, 0, 0, 0, 0);
        Content.onEnter(this);
    }

    public void ask(List<Choice> c) { choices = c; }

    public void fail() { emit(E_FAIL, 0, 0, 0, 0); barnaby(Content.failLine(this)); }

    /** Death joke, then a free rewind to just before the fatal click. */
    public void die(String... jokes) {
        if (!deathsOn) { barnaby(Content.SAFE_DEATH_LINES[rng.nextInt(Content.SAFE_DEATH_LINES.length)]); return; }
        deaths++;
        String snap = rewindSnapBefore;
        for (String j : jokes) say(Content.NARRATOR, j);
        say(Content.NARRATOR, "Barnaby has died. (" + deaths + (deaths == 1 ? " time" : " times") + ".) Rewinding, because this isn't 1990.");
        emit(E_DEATH, deaths, 0, 0, 0);
        rewindSnap = snap; rewindPending = true;
    }
    String rewindSnapBefore;

    public void startBattle(int opponent, int winsNeeded, int maxLosses, boolean teaches, Act onWin, Act onLose) {
        Battle b = new Battle();
        b.opponent = opponent; b.winsNeeded = winsNeeded; b.maxLosses = maxLosses; b.teaches = teaches;
        b.onWin = onWin; b.onLose = onLose;
        List<Integer> unknown = new ArrayList<>(), known = new ArrayList<>();
        for (int i = 0; i < Content.INSULTS.length; i++) (comebacks.contains(i) ? known : unknown).add(i);
        Collections.shuffle(unknown, rng); Collections.shuffle(known, rng);
        if (teaches) { b.order.addAll(unknown); b.order.addAll(known); } // the teacher picks what you don't know
        else { List<Integer> all = new ArrayList<>(known); all.addAll(unknown); Collections.shuffle(all, rng); b.order.addAll(all); }
        battle = b;
    }

    /** Comeback options shown during a battle: learned comebacks plus two fallbacks. */
    public List<String> battleOptions() {
        List<String> o = new ArrayList<>();
        for (int i : comebacks) o.add(Content.INSULTS[i][1]);
        o.add(Content.FALLBACKS[0]);
        o.add(Content.FALLBACKS[1]);
        return o;
    }

    void nextInsult() {
        Battle b = battle;
        if (b.order.isEmpty()) for (int i = 0; i < Content.INSULTS.length; i++) b.order.add(i);
        b.insult = b.order.remove(0);
        say(b.opponent, Content.INSULTS[b.insult][0]);
    }

    void answer(int i) {
        Battle b = battle;
        List<Integer> known = new ArrayList<>(comebacks);
        int picked = i < known.size() ? known.get(i) : -1;
        int ins = b.insult; b.insult = -1;
        if (picked == ins) {
            b.wins++;
            barnaby(Content.INSULTS[ins][1]);
            emit(E_INSULT_OK, b.wins, 0, 0, 0);
            say(b.opponent, Content.HIT_REACTIONS[rng.nextInt(Content.HIT_REACTIONS.length)]);
        } else {
            b.losses++;
            barnaby(picked >= 0 ? Content.INSULTS[picked][1] : Content.FALLBACKS[Math.max(0, i - known.size()) % 2]);
            emit(E_INSULT_BAD, b.losses, 0, 0, 0);
            if (b.teaches) {
                say(b.opponent, "Wrong, you soggy biscuit. The answer is: \"" + Content.INSULTS[ins][1] + "\"");
                if (comebacks.add(ins)) emit(E_LEARN, ins, 0, 0, 0);
            } else say(b.opponent, Content.MISS_TAUNTS[rng.nextInt(Content.MISS_TAUNTS.length)]);
        }
        if (b.wins >= b.winsNeeded) { battle = null; emit(E_BATTLE_WIN, 0, 0, 0, 0); b.onWin.run(this); }
        else if (b.losses >= b.maxLosses) { battle = null; emit(E_BATTLE_LOSE, 0, 0, 0, 0); b.onLose.run(this); }
    }

    public void emit(int type, int a, float x, float y, float z) { events.add(new Event(type, a, x, y, z)); }

    // ================= internals =================

    void walkTo(float x, float y) {
        tx = x; ty = y;
        walking = Math.abs(tx - px) > ARRIVE || Math.abs(ty - py) > ARRIVE;
    }

    void runPending() {
        Hot h = pendingHot; if (h == null) return;
        pendingHot = null;
        if (h.wx < px - 4) facingLeft = true; else if (h.wx > px + 4) facingLeft = false;
        rewindSnapBefore = write();
        String item = pendingItem; pendingItem = null;
        if (item != null && pendingButton == 0) {
            held = null;
            emit(E_USE, 0, h.x + h.w / 2, h.y + h.h / 2, 0);
            if (!h.onItem.run(this, item)) fail();
        } else if (item != null) {
            held = null;
        } else if (pendingButton == 0) {
            if (!h.exit) emit(E_USE, 0, h.x + h.w / 2, h.y + h.h / 2, 0);
            h.onLeft.run(this);
        } else h.onRight.run(this);
    }

    static float clampX(Scene s, float x) { return Math.max(s.minX, Math.min(s.maxX, x)); }
    static float clampY(Scene s, float y) { return Math.max(s.floorLo, Math.min(s.floorHi, y)); }

    // ================= save / rewind =================

    public String write() {
        StringBuilder sb = new StringBuilder();
        sb.append("v=1\n");
        sb.append("diff=").append(diff).append('\n');
        sb.append("scene=").append(scene).append('\n');
        sb.append("x=").append(px).append('\n').append("y=").append(py).append('\n');
        sb.append("inv=").append(String.join(",", inv)).append('\n');
        sb.append("flags=").append(String.join(",", new TreeSet<>(flags))).append('\n');
        StringBuilder c = new StringBuilder();
        for (int i : comebacks) { if (c.length() > 0) c.append(','); c.append(i); }
        sb.append("comebacks=").append(c).append('\n');
        sb.append("deaths=").append(deaths).append('\n');
        sb.append("hints=").append(hintsUsed).append('\n');
        sb.append("time=").append(playTime).append('\n');
        return sb.toString();
    }

    public void read(String s) {
        Map<String, String> m = new HashMap<>();
        for (String l : s.split("\n")) { int k = l.indexOf('='); if (k > 0) m.put(l.substring(0, k), l.substring(k + 1)); }
        inv.clear(); flags.clear(); comebacks.clear();
        for (String v : m.getOrDefault("inv", "").split(",")) if (!v.isEmpty()) inv.add(v);
        for (String v : m.getOrDefault("flags", "").split(",")) if (!v.isEmpty()) flags.add(v);
        for (String v : m.getOrDefault("comebacks", "").split(",")) if (!v.isEmpty()) comebacks.add(Integer.parseInt(v));
        // deaths and hints are a running count: never rewound
        deaths = Math.max(deaths, Integer.parseInt(m.getOrDefault("deaths", "0")));
        hintsUsed = Math.max(hintsUsed, Integer.parseInt(m.getOrDefault("hints", "0")));
        playTime = Math.max(playTime, Float.parseFloat(m.getOrDefault("time", "0")));
        scene = m.getOrDefault("scene", "ship");
        px = tx = Float.parseFloat(m.getOrDefault("x", "900"));
        py = ty = Float.parseFloat(m.getOrDefault("y", "200"));
        walking = false; held = null; pendingHot = null; battle = null; choices = Collections.emptyList();
        lines.clear(); line = null; ended = flags.contains("ended");
    }

    public static Diff diffOf(String save) {
        for (String l : save.split("\n")) if (l.startsWith("diff=")) return Diff.valueOf(l.substring(5));
        return Diff.CASUAL;
    }
}
