package com.saedarm.malady;

import com.saedarm.malady.Adventure.*;

import java.util.*;

/**
 * Chapter 1: Port Perihelion. All scenes, hotspots, items, dialogue, insults and hints.
 * Plain data and small lambdas; the rules engine in Adventure runs them.
 */
public final class Content {
    private Content() {}

    // ---- speakers ----
    public static final int BARNABY = 0, GORDON = 1, MOTHER = 2, VEND = 3, SALT = 4, BARTENDER = 5,
            MERCHANT = 6, HARBOR = 7, NARRATOR = 8, CREW = 9;
    public static final String[] SPEAKER_NAMES = {"Barnaby", "Gordon", "M.O.T.H.E.R.", "Vend-O-Matic", "Old Salt",
            "Dolores", "Zib", "Harbormaster", "", "Crew"};

    // ---- insult battle: {insult, comeback}. Comebacks rhyme with their insult. ----
    public static final String[][] INSULTS = {
        {"I've met space slugs with more charm in their face!", "And I've met yours, which is why I fled into space."},
        {"You fight like a freezer that's stuck on defrost!", "And you steer like a tourist who's hopelessly lost."},
        {"There's no one as dumb in the whole Oort Cloud!", "Then why are you saying it quite so loud?"},
        {"Your ship smells like socks that were frozen for years!", "That's the smell of your crew's frozen tears."},
        {"My cannons will turn you to cosmic debris!", "They're aimed at your foot. Go on, fire and see."},
        {"You're the worst pirate this side of Pluto!", "Pluto got demoted. You never got promoted, though."},
    };
    public static final String[] FALLBACKS = {"Oh yeah? Well... your face is a face!", "I'm rubber, you're... space glue?"};
    public static final String[] HIT_REACTIONS = {"Ouch. That one had rhythm.", "...I need to sit down. I don't have legs, but I need to.",
            "Fine. FINE. Point to the bald one.", "That's going in my diary. Which I keep in my feelings."};
    public static final String[] MISS_TAUNTS = {"That wasn't even a sentence.", "Was that an insult or a sneeze?",
            "I've been insulted better by a parking meter.", "Try again when your brain finishes loading."};
    public static final String[] SAFE_DEATH_LINES = {"On second thought, I'd like to keep being alive.",
            "My instincts are screaming. Normally I ignore them, but they've got a point."};

    static final String[] FAIL = {"That won't work.", "I'm not doing that. I have some standards. They're low, but they exist.",
            "I'd try that, but physics would sue me.", "Nope.", "I've done dumber things today, but not that one.",
            "If I do that, M.O.T.H.E.R. will tell everyone."};
    static String failLine(Adventure a) { return FAIL[a.rng.nextInt(FAIL.length)]; }

    // ---- items ----
    static final Map<String, String> ITEMS = new LinkedHashMap<>();
    static {
        ITEMS.put("doubloon", "Space Doubloon");
        ITEMS.put("lamp", "Heat Lamp");
        ITEMS.put("lamp_empty", "Bulbless Heat Lamp");
        ITEMS.put("bulb", "Stolen 'I' Bulb");
        ITEMS.put("spork", "Lucky Spork");
        ITEMS.put("cure", "Scurvy-B-Gone Gummies");
    }
    public static String itemName(String id) { return ITEMS.getOrDefault(id, id); }

    public static String itemLook(String id) {
        switch (id) {
            case "doubloon": return "A space doubloon. It's the currency of pirates, and the currency of people who are also pirates.";
            case "lamp": return "A heat lamp. Rated for 'warming food, thawing heads, and emotional support.'";
            case "lamp_empty": return "A heat lamp with no bulb. Zib called it 'some assembly required.' Zib is a liar.";
            case "bulb": return "The 'I' from the cantina's EXIT sign. Now there's no 'I' in EXIT. There was never an 'I' in team, either.";
            case "spork": return "Old Salt's lucky spork. It's lucky in the sense that nobody has thrown it away yet.";
            case "cure": return "Scurvy-B-Gone Gummies. 'Now with 4% real vitamin C and 96% hope.'";
            default: return "It's a thing.";
        }
    }

    static boolean combine(Adventure a, String x, String y) {
        if ((x.equals("lamp_empty") && y.equals("bulb")) || (x.equals("bulb") && y.equals("lamp_empty"))) {
            a.take("lamp_empty"); a.take("bulb"); a.give("lamp");
            a.barnaby("Bulb in, lamp on. I am basically an electrician now. Please don't tell the electricians.");
            return true;
        }
        return false;
    }

    // ================= build =================

    static void build(Adventure a) {
        boolean mega = a.diff == Diff.MEGA;

        scene(a, "ship", "The Mildly Haunted Comet", 210, 330, 260, 1700, 960, 260);
        scene(a, "dock", "Port Perihelion: Frozen Dock", 210, 330, 160, 1780, 1600, 250);
        scene(a, "market", "Port Perihelion: Comet Bazaar", 210, 330, 160, 1780, 300, 250);
        scene(a, "cantina", "The Event Horizon Cantina", 210, 330, 160, 1780, 1650, 250);
        scene(a, "starmap", "Star Map", 0, 0, 0, 0, 0, 0);

        a.todo("dock", "Dock without hitting the dock");
        a.todo("heat", "Find something hot enough to thaw Gordon");
        a.todo("thaw", "Thaw out Gordon (the head in the jar)");
        a.todo("learn", "Learn " + needed(a) + " vending machine comebacks");
        a.todo("vend", "Get the scurvy cure out of the machine");
        a.todo("cure", "Cure the crew");
        a.todo("froze", "Find out who froze the harbormaster");

        // ---------------- SHIP ----------------
        Hot h;
        h = hot(a, "jar", "ship", "Gordon's Jar", 1240, 250, 110, 150, 1180, 240);
        h.speaker = GORDON;
        h.left = x -> x.is("thawed") ? "Talk to Gordon" : "Tap on the frozen jar";
        h.right = x -> "Look at Gordon";
        h.onLeft = x -> {
            if (!x.is("thawed")) { x.barnaby("Gordon? Blink once if you're frozen. ...He blinked zero times. That's a frozen amount of times."); return; }
            gordonTalk(x);
        };
        h.onRight = x -> x.barnaby(x.is("thawed")
                ? "Gordon. A disembodied head in a jar of blue goo. Former navigator. Current know-it-all."
                : "Gordon, my navigator. He's a head in a jar, and right now that jar is a popsicle. The heater broke. Again.");
        h.onItem = (x, i) -> {
            if (i.equals("lamp")) {
                if (x.is("thawed")) { x.say(GORDON, "Get that out of my face, I'm already thawed. I'm starting to tan."); return true; }
                x.set("thawed"); x.complete("thaw"); x.emit(Adventure.E_THAW, 0, 0, 0, 0);
                x.barnaby("Come on, little head... come on...");
                x.say(GORDON, "GAAAH! Who turned off the heater? Was it you? It was you. It's always you.");
                x.barnaby("Gordon! You're alive! Well. As alive as a head gets.");
                x.say(GORDON, "Barnaby, your whole crew has scurvy and you're standing here pointing a lamp at me. Priorities.");
                x.say(GORDON, "Press G any time you want my opinion. You won't want it. You'll need it.");
                return true;
            }
            if (i.equals("lamp_empty")) { x.barnaby("The lamp has no bulb. Right now it's just a lamp-shaped disappointment."); return true; }
            if (i.equals("cure")) { x.say(GORDON, "I'm a head. I don't have a crew. Or a spleen. Give it to the crew."); return x.is("thawed"); }
            return false;
        };

        h = hot(a, "couch", "ship", "Saggy Couch", 360, 230, 300, 130, 560, 230);
        h.left = x -> "Search the couch cushions";
        h.onLeft = x -> {
            if (x.is("couch")) { x.barnaby("Nothing left in here but crumbs and a deep sense of shame."); return; }
            x.set("couch"); x.give("doubloon");
            x.barnaby("A space doubloon! Also three peanuts and a sock I've been looking for since 2391.");
        };
        h.onRight = x -> x.barnaby("The captain's couch. It's where all my best plans are made, and all my worst naps are taken.");

        h = hot(a, "crew", "ship", "Scurvy-Stricken Crew", 1500, 230, 300, 210, 1460, 240);
        h.speaker = CREW;
        h.left = x -> x.done("cure") ? "Check on the crew" : "Comfort the crew";
        h.onLeft = x -> {
            if (x.done("cure")) { x.say(CREW, "We feel GREAT, Captain! Ready to plunder! Or nap! Mostly nap."); return; }
            String[] l = {"Uuughhhh... Captain... my teeth are leaving me...", "Captain, I can taste colors. Is that scurvy?",
                    "Tell my mother I died doing what I loved. Lying down."};
            x.say(CREW, l[x.rng.nextInt(l.length)]);
            x.barnaby("Hang in there, crew. I'm going to get you a cure. Probably. At least once.");
        };
        h.onRight = x -> x.barnaby(x.done("cure") ? "My crew, healthy again. Their gums are back to their normal disgusting pink."
                : "My entire crew has space scurvy. Turns out you can't live on freeze-dried hot dogs. Who knew? (Everyone. Everyone knew.)");
        h.onItem = (x, i) -> {
            if (!i.equals("cure")) return false;
            x.take("cure"); x.complete("cure");
            x.barnaby("Gummies for everyone! Chew, don't swallow. Actually, swallow. That's how it works.");
            x.say(CREW, "...My gums... they're coming back! I can feel my teeth again! Which is honestly worse!");
            checkEnd(x);
            return true;
        };

        h = hot(a, "mother", "ship", "M.O.T.H.E.R.", 820, 520, 160, 200, 900, 250);
        h.speaker = MOTHER;
        h.left = x -> "Ask M.O.T.H.E.R. for a hint";
        h.onLeft = Content::hint;
        h.onRight = x -> x.say(MOTHER, "I'm the ship's Mostly Obedient Tactical Helper and Emotional Regulator. I regulate your emotions by judging them.");
        h.onItem = (x, i) -> { x.say(MOTHER, "Please don't put things in my vents. The last captain did that. He's in my vents now."); return true; };

        h = hot(a, "airlock", "ship", "Airlock", 1000, 250, 150, 330, 1080, 240);
        h.left = x -> "Let in some fresh air";
        h.onLeft = x -> x.die("Barnaby opened the airlock to 'air the place out.'", "The place was aired out. So was Barnaby.");
        h.onRight = x -> x.barnaby("The airlock. There's a sticky note on it that says 'NOT A WINDOW' in my handwriting. I don't remember writing it.");

        h = hot(a, "mapconsole", "ship", "Star Map Console", 300, 450, 200, 190, 400, 240);
        h.left = x -> "Open the star map";
        h.onLeft = x -> x.goTo("starmap", 0, 0);
        h.onRight = x -> x.barnaby("The star map. It shows every place in the Oort Cloud I can't afford to go to.");

        h = exit(a, "ship_out", "ship", "Gangplank", 1720, 230, 160, 300, 1700, 250, "dock", 1600, 250);
        h.left = x -> "Go out to the Frozen Dock";

        // ---------------- DOCK ----------------
        h = hot(a, "vend", "dock", "Vend-O-Matic 3000", 640, 250, 170, 330, 860, 240);
        h.speaker = VEND;
        h.left = x -> x.done("vend") ? "Insult the vending machine for fun" : "Insult the vending machine";
        h.right = x -> "Look at its tiny judgmental screen";
        h.onLeft = Content::vendBattle;
        h.onRight = x -> x.barnaby(x.done("vend")
                ? "The Vend-O-Matic 3000. It's sulking. The screen just says ':('."
                : "The Vend-O-Matic 3000. It has the only scurvy cure in port. A sign says 'NO COINS. INSULTS ONLY. MUST RHYME.'");
        h.onItem = (x, i) -> {
            if (i.equals("doubloon")) { x.say(VEND, "Money? Ew. What is this, a store? I accept rhymes and rhymes only."); return true; }
            if (i.equals("spork")) { x.say(VEND, "Don't you dare spork me."); return true; }
            return false;
        };

        h = hot(a, "harbor", "dock", "Frozen Harbormaster", 1180, 250, 130, 300, 1120, 240);
        h.speaker = HARBOR;
        h.visible = x -> true;
        h.left = x -> x.done("froze") ? "Talk to the harbormaster" : "Lick the frozen harbormaster";
        h.right = x -> "Look at the frozen harbormaster";
        h.onLeft = x -> {
            if (x.done("froze")) { x.say(HARBOR, "Thanks again for thawing me out. Docking fee's waived. That's the reward. That's the whole reward."); return; }
            x.die("Barnaby licked the frozen harbormaster.", "His tongue stuck. Then the rest of him stuck.", "He is now a matching set.");
        };
        h.onRight = x -> x.barnaby(x.done("froze") ? "The harbormaster. Thawed, damp, and a little embarrassed."
                : "The harbormaster, frozen mid-sneeze. Somebody or something did this. Also, he was clearly about to sneeze on the paperwork.");
        h.onItem = (x, i) -> {
            if (i.equals("lamp")) {
                if (x.done("froze")) { x.say(HARBOR, "Please. I'm already thawed. I'm starting to sweat in places I didn't know I had."); return true; }
                if (!x.is("lore")) { x.barnaby("I shouldn't thaw a stranger until I know why he's frozen. He could be frozen for a reason. Like being a jerk."); return true; }
                x.complete("froze"); x.emit(Adventure.E_THAW, 1, 0, 0, 0);
                x.say(HARBOR, "...ACHOO! Oh! Oh, thank the stars. How long was I out?");
                x.barnaby("Long enough for a vending machine to unionize.");
                x.say(HARBOR, "It's the Malady, kid. Every hundred years the Oort Cloud gets sick, and whatever it sneezes on freezes solid.");
                x.say(HARBOR, "It's spreading inward. Take this chart. Find the source before the whole solar system ends up in a freezer.");
                x.barnaby("A quest! With a chart! I've always wanted a chart.");
                checkEnd(x);
                return true;
            }
            if (i.equals("lamp_empty")) { x.barnaby("No bulb. I can't thaw him with good intentions. I've tried that on Gordon."); return true; }
            return false;
        };

        h = hot(a, "sign", "dock", "Port Perihelion Sign", 1460, 520, 260, 120, 1560, 240);
        h.left = x -> "Read the fine print";
        h.onLeft = x -> x.barnaby("'Port Perihelion. Closest to the Sun we ever get. Still freezing. Gift shop closed due to frostbite.'");
        h.onRight = x -> x.barnaby("A welcome sign. Someone carved 'TURN BACK' into it, then 'just kidding', then 'not kidding'.");

        h = exit(a, "dock_ship", "dock", "The Mildly Haunted Comet", 1650, 330, 250, 380, 1720, 260, "ship", 1650, 250);
        h.left = x -> "Board your ship";
        exit(a, "dock_market", "dock", "To the Comet Bazaar", 1800, 200, 120, 160, 1780, 240, "market", 220, 250).left = x -> "Walk to the Comet Bazaar";
        exit(a, "dock_cantina", "dock", "The Event Horizon Cantina", 60, 240, 220, 320, 200, 250, "cantina", 1650, 250).left = x -> "Go into the cantina";

        // ---------------- MARKET ----------------
        h = hot(a, "zib", "market", "Zib the Merchant", 820, 250, 180, 300, 760, 240);
        h.speaker = MERCHANT;
        h.left = x -> "Talk to Zib";
        h.right = x -> "Look at Zib";
        h.onLeft = Content::zibTalk;
        h.onRight = x -> x.barnaby("Zib. Four arms, three eyes, two prices for everything: the real one and the one he tells me.");
        h.onItem = (x, i) -> {
            if (i.equals("doubloon")) { zibBuy(x); return true; }
            if (i.equals("spork")) { x.say(MERCHANT, "I'd give you nothing for that spork. Less than nothing. I'd charge you to take it."); return true; }
            return false;
        };

        h = hot(a, "junk", "market", "Junk Pile", 1260, 230, 320, 170, 1300, 240);
        h.left = x -> "Dig through the junk";
        h.onLeft = x -> {
            if (x.is("junk")) { x.barnaby("Just broken robot parts and a VHS tape labeled 'DO NOT WATCH.' I'm not going to watch it. Yet."); return; }
            x.set("junk"); x.give("spork");
            x.barnaby("A spork! Engraved: 'Property of Old Salt. If found, you're not as lucky as me.'");
        };
        h.onRight = x -> x.barnaby("Zib's 'Discount Treasures.' The word 'treasures' is doing a lot of work there.");

        h = hot(a, "heatstall", "market", "Heat Lamp Display", 1080, 450, 150, 180, 1100, 240);
        h.left = x -> "Grab a heat lamp";
        h.onLeft = x -> x.say(MERCHANT, "Hands off unless you've got a doubloon! Those lamps are worth their weight in lamps!");
        h.onRight = x -> x.barnaby("Heat lamps. Hot enough to thaw a frozen head. Not that I know any frozen heads. I know one.");

        exit(a, "market_dock", "market", "Back to the Frozen Dock", 0, 200, 140, 180, 180, 240, "dock", 1720, 250).left = x -> "Walk back to the dock";

        // ---------------- CANTINA ----------------
        h = hot(a, "dolores", "cantina", "Dolores the Bartender", 820, 330, 160, 260, 860, 250);
        h.speaker = BARTENDER;
        h.left = x -> "Talk to Dolores";
        h.onLeft = Content::doloresTalk;
        h.onRight = x -> x.barnaby("Dolores. She's been tending this bar since before the bar was built. Nobody knows how.");

        h = hot(a, "salt", "cantina", "Old Salt", 420, 230, 200, 260, 620, 240);
        h.speaker = SALT;
        h.left = x -> x.is("sporked") ? "Challenge Old Salt to an insult duel" : "Talk to Old Salt";
        h.onLeft = Content::saltTalk;
        h.onRight = x -> x.barnaby("Old Salt. Retired pirate. Legend says he once insulted a black hole until it collapsed. Into a smaller black hole.");
        h.onItem = (x, i) -> {
            if (!i.equals("spork")) return false;
            x.take("spork"); x.set("sporked");
            x.say(SALT, "MY SPORK! Me lucky spork! I'd know those three and a half tines anywhere!");
            x.say(SALT, "Alright, whelp. I owe ya. I'll teach ya to duel with words. Click me again when you're ready to be humiliated.");
            return true;
        };

        h = hot(a, "grog", "cantina", "Liquid Nitrogen Grog", 1020, 450, 90, 120, 1000, 250);
        h.left = x -> "Drink the Liquid Nitrogen Grog";
        h.onLeft = x -> x.die("Barnaby drank the Liquid Nitrogen Grog in one gulp.", "He is now the coldest he has ever been, and the last thing he will ever be.");
        h.onRight = x -> x.barnaby("Liquid Nitrogen Grog. The menu says 'sip responsibly'. The menu has frost on it.");

        h = hot(a, "exitsign", "cantina", "EXIT Sign", 1500, 720, 200, 80, 1500, 250);
        h.visible = x -> x.diff == Diff.MEGA;
        h.left = x -> x.is("bulb") ? "Admire your handiwork" : "Steal a bulb from the EXIT sign";
        h.onLeft = x -> {
            if (x.is("bulb")) { x.barnaby("It says 'EX T' now. Some poor guy is going to think this is the bar where he meets his ex."); return; }
            x.set("bulb"); x.give("bulb");
            x.barnaby("I'll just take the 'I'. Nobody needs to know where the exit is. That's what panic is for.");
        };
        h.onRight = x -> x.barnaby(x.is("bulb") ? "'EX T'. Very mysterious now." : "An EXIT sign. The 'I' is a standard heat-lamp bulb. Good to know. No reason.");

        exit(a, "cantina_out", "cantina", "Back to the Frozen Dock", 1780, 230, 140, 360, 1760, 240, "dock", 220, 250).left = x -> "Leave the cantina";

        a.goTo("ship", 960, 260);
        a.complete("dock");
        a.say(NARRATOR, "Port Perihelion, the far edge of the Oort Cloud. Captain Barnaby Spacklethorpe arrives with a ship, a dream, and a crew full of scurvy.");
        a.say(MOTHER, "Docking complete. You hit the dock. Twice. The dock has filed a complaint.");
        a.say(MOTHER, "Also, the heater broke and Gordon froze solid. And the crew has space scurvy. Busy day, Captain.");
        a.barnaby("Right. Step one: find money. Step two: everything else. Step three: be a legend.");
    }

    static int needed(Adventure a) { return a.diff == Diff.MEGA ? 3 : 2; }

    static void onEnter(Adventure a) {
        if (a.scene.equals("dock") && !a.is("dockline")) { a.set("dockline"); a.barnaby("Brrr. Port Perihelion: where the air is so cold it's technically a solid."); }
        if (a.scene.equals("cantina") && !a.is("cantinaline")) { a.set("cantinaline"); a.say(BARTENDER, "Welcome to the Event Horizon. You can check in, but your tab can never leave."); }
        if (a.scene.equals("market") && !a.is("marketline")) { a.set("marketline"); a.say(MERCHANT, "Customer! A real one! Everything is on sale! The sale is that I'm selling it!"); }
    }

    static void checkEnd(Adventure a) {
        if (a.done("cure") && a.done("froze") && !a.is("ended")) {
            a.set("ended");
            a.say(GORDON, "Crew's cured, harbormaster's thawed, and we have a chart. Barnaby, I think you did a competent thing.");
            a.barnaby("Set a course for the source of the Malady! Wherever it is! Gordon, where is it?");
            a.say(GORDON, "Deeper into the Oort Cloud. Where it's colder, darker, and the vending machines are meaner.");
            a.say(NARRATOR, "End of Chapter One. The Oort Cloud isn't done with you yet.");
            a.ended = true;
            a.emit(Adventure.E_END, 0, 0, 0, 0);
        } else if (a.done("froze") && !a.done("cure")) {
            a.say(GORDON, "Great, a quest. Now go give the gummies to your crew. Their teeth are sliding around in there.");
        }
    }

    // ---------------- conversations ----------------

    static void zibTalk(Adventure a) {
        List<Choice> c = new ArrayList<>();
        if (!a.has("lamp") && !a.has("lamp_empty") && !a.is("boughtlamp"))
            c.add(new Choice("I'd like one heat lamp, please.", Content::zibBuy));
        c.add(new Choice("What's with the vending machine on the dock?", x -> {
            x.barnaby("What's with the vending machine on the dock?");
            x.say(MERCHANT, "Vend-O-Matic 3000. Smart AI. Too smart. It decided money is beneath it. Now it only gives stuff to people who out-insult it.");
            x.say(MERCHANT, "Old Salt in the cantina is the only one who ever beat it. Ask him. Bring earplugs.");
        }));
        c.add(new Choice("Who froze the harbormaster?", x -> {
            x.barnaby("Who froze the harbormaster?");
            x.say(MERCHANT, "Don't know, don't care, don't charge for that information. Which tells you how worthless it is.");
        }));
        c.add(new Choice("Why do you have four arms?", x -> {
            x.barnaby("Why do you have four arms?");
            x.say(MERCHANT, "Two to take your money and two to wave goodbye to it.");
        }));
        c.add(new Choice("Bye.", x -> { x.barnaby("Bye."); x.say(MERCHANT, "Come back when you're richer! Or dumber! Ideally both!"); }));
        a.ask(c);
    }

    static void zibBuy(Adventure a) {
        a.barnaby("I'd like one heat lamp, please.");
        if (!a.has("doubloon")) { a.say(MERCHANT, "And I'd like one customer who has money. We'll both keep dreaming."); return; }
        a.take("doubloon"); a.set("boughtlamp");
        if (a.diff == Diff.MEGA) {
            a.give("lamp_empty");
            a.say(MERCHANT, "One heat lamp! Bulb sold separately. Bulbs are out of stock. Bulbs were never in stock.");
            a.barnaby("That's a scam.");
            a.say(MERCHANT, "That's retail.");
        } else {
            a.give("lamp");
            a.say(MERCHANT, "One heat lamp! Bulb included, because I'm in a good mood. Don't tell anyone.");
        }
        a.complete("heat");
    }

    static void doloresTalk(Adventure a) {
        List<Choice> c = new ArrayList<>();
        if (a.is("clue") && !a.is("lore"))
            c.add(new Choice("Gordon says the harbormaster's frost is a curse. What do you know?", x -> {
                x.barnaby("Gordon says the harbormaster's frost isn't weather. It's a curse. What do you know?");
                x.say(BARTENDER, "Hmph. Not a curse. A malady. The Oort Cloud gets sick every hundred years. It sneezes ice.");
                x.say(BARTENDER, "Harbormaster got sneezed on. A good heat lamp will thaw him. A bad heat lamp will make soup.");
                x.set("lore");
            }));
        c.add(new Choice("What's good here?", x -> {
            x.barnaby("What's good here?");
            x.say(BARTENDER, "The exit. Everything else is grog. The Liquid Nitrogen Grog is for decoration. Mostly.");
        }));
        c.add(new Choice("How do I beat the vending machine?", x -> {
            x.barnaby("How do I beat the vending machine?");
            x.say(BARTENDER, "Rhyme better than it. Old Salt over there knows every comeback in the Cloud. He's been moping since he lost his lucky spork.");
        }));
        c.add(new Choice("Do you serve anything that won't kill me?", x -> {
            x.barnaby("Do you serve anything that won't kill me?");
            x.say(BARTENDER, "Water. Nobody's ever ordered it. I think it's gone bad.");
        }));
        c.add(new Choice("Never mind.", x -> x.barnaby("Never mind.")));
        a.ask(c);
    }

    static void saltTalk(Adventure a) {
        if (!a.is("sporked")) {
            a.say(SALT, "Leave me be. I haven't dueled since I lost me lucky spork. Without it I'm just Old. Not even Salt.");
            return;
        }
        a.say(SALT, "Insult duel! I'll insult you. You fire back. Miss, and I'll tell you what you should have said. Pay attention.");
        a.startBattle(SALT, 2, 3, true, x -> {
            x.say(SALT, "Hah! Not bad, whelp. Not good. But not bad.");
            afterSalt(x);
        }, x -> {
            x.say(SALT, "Ye lost! But ye learned. That's the pirate way. The other pirate way is stabbing.");
            afterSalt(x);
        });
    }

    static void afterSalt(Adventure a) {
        int n = a.comebacks.size();
        if (n >= needed(a)) {
            if (!a.done("learn")) a.complete("learn");
            if (n < INSULTS.length)
                a.barnaby("I know " + n + " comebacks now. Enough to take on a vending machine. Probably.");
        } else a.barnaby("I only know " + n + " comeback" + (n == 1 ? "" : "s") + ". I should duel Old Salt again.");
    }

    static void vendBattle(Adventure a) {
        if (a.done("vend")) { a.say(VEND, "Go away. I'm processing my feelings. Slowly. I'm a vending machine."); return; }
        a.say(VEND, "A CUSTOMER. How tragic for you. Beat me in a rhyming insult duel and the cure is yours. Lose, and you lose.");
        int needed = needed(a);
        a.startBattle(VEND, needed, 2, false, x -> {
            x.say(VEND, "...Fine. FINE. Take your gummies. *clunk*");
            x.emit(Adventure.E_VEND, 0, 0, 0, 0);
            x.give("cure");
            if (!x.done("learn")) x.complete("learn");
            x.complete("vend");
            x.barnaby("Scurvy-B-Gone Gummies! Now with 4% real vitamin C!");
        }, x -> {
            x.say(VEND, "LOSER. Please insert dignity to continue.");
            x.barnaby("I need more comebacks. Old Salt in the cantina knows them all.");
        });
    }

    static void gordonTalk(Adventure a) {
        if (!a.is("thawed")) return;
        switch (a.scene) {
            case "dock":
                if (!a.is("clue")) {
                    a.set("clue");
                    a.say(GORDON, "Look at the harbormaster. That frost has a swirl pattern. That's not weather, Barnaby. That's a curse.");
                    a.say(GORDON, "Bartenders always know about curses. It's in their union contract.");
                } else a.say(GORDON, "A vending machine that only takes insults. This is the future we were promised, and it's dumb.");
                break;
            case "ship": a.say(GORDON, a.done("cure") ? "The crew's cured. Now they're just regular gross." : "Your crew is turning blue. Not the fun blue. The scurvy blue."); break;
            case "market": a.say(GORDON, "Zib once sold me a hat. I'm a head in a jar. Think about that."); break;
            case "cantina": a.say(GORDON, a.is("sporked") ? "Old Salt knows every comeback. Lose to him on purpose. Learn from his gloating." : "Old Salt's looking for something. Pirates and their lucky cutlery."); break;
            default: a.say(GORDON, "I'm a head. I can't see the stars from in here. Describe them to me. Actually, don't.");
        }
    }

    // ---------------- hints (M.O.T.H.E.R.) ----------------

    static final Map<String, String[]> HINTS = new HashMap<>();
    static {
        HINTS.put("dock", new String[]{"You need money. Pirates keep money in two places: chests and couches.",
                "Search the couch cushions, Captain. I've seen what falls out of your pockets.",
                "Click the couch. Left click. The couch. On this ship. Please."});
        HINTS.put("heat", new String[]{"Gordon needs heat. The Comet Bazaar sells hot things. You are broke. Pirates keep money in couches.",
                "Search the couch on this ship for money, then visit Zib at the Comet Bazaar. He sells heat lamps.",
                "Couch, then doubloon, then give the doubloon to Zib for a heat lamp."});
        HINTS.put("thaw", new String[]{"You have a heat source and a frozen head. I believe in you. Mildly.",
                "Pick up the heat lamp from your inventory and use it on Gordon's jar.",
                "MEGA-MALADY NOTE: a lamp without a bulb won't help. The cantina's EXIT sign has a bulb you could... borrow."});
        HINTS.put("learn", new String[]{"Someone in the cantina knows every rhyming comeback in the Cloud.",
                "Old Salt wants his lucky spork back. Zib's junk pile is where lost things go to be sold.",
                "Give the spork to Old Salt, then duel him. When you miss, he tells you the right comeback. Losing is learning."});
        HINTS.put("vend", new String[]{"You have comebacks now. Go show that vending machine some rhymes.",
                "When the Vend-O-Matic insults you, pick the comeback that rhymes with its insult.",
                "If you keep losing, duel Old Salt more until you know all six comebacks."});
        HINTS.put("cure", new String[]{"You have the gummies. Your crew has the scurvy. These two facts want to meet.",
                "Your crew is on the ship.", "Use the Scurvy-B-Gone Gummies on the crew."});
        HINTS.put("froze", new String[]{"Gordon is good at noticing things. Ask him about the frozen harbormaster. Press G on the dock.",
                "Bartenders know about curses. Ask Dolores in the cantina once Gordon has spotted something.",
                "Once Dolores explains the Malady, use the heat lamp on the harbormaster."});
    }

    static void hint(Adventure a) {
        String id = a.currentTodo();
        if (id == null) { a.say(MOTHER, "You're done, Captain. I have nothing to add except my disappointment, which is free."); return; }
        String key = "hint:" + id;
        int n = 0; while (a.is(key + n)) n++;
        String[] h = HINTS.get(id);
        if (n >= h.length) n = h.length - 1;
        a.set(key + n);
        a.hintsUsed++;
        a.emit(Adventure.E_HINT, n, 0, 0, 0);
        String tag = n == 0 ? "" : n == 1 ? "Fine. " : "Ugh. Spelling it out: ";
        a.say(MOTHER, tag + h[n]);
    }

    // ---------------- builder helpers ----------------

    static void scene(Adventure a, String id, String title, float lo, float hi, float minX, float maxX, float sx, float sy) {
        Scene s = new Scene();
        s.id = id; s.title = title; s.floorLo = lo; s.floorHi = hi; s.minX = minX; s.maxX = maxX; s.startX = sx; s.startY = sy;
        a.scenes.put(id, s);
    }

    static Hot hot(Adventure a, String id, String scene, String name, float x, float y, float w, float h, float wx, float wy) {
        Hot t = new Hot();
        t.id = id; t.scene = scene; t.name = name; t.x = x; t.y = y; t.w = w; t.h = h; t.wx = wx; t.wy = wy;
        t.right = q -> "Look at " + name;
        t.onRight = q -> q.barnaby("It's the " + name + ".");
        a.hots.add(t);
        return t;
    }

    static Hot exit(Adventure a, String id, String scene, String name, float x, float y, float w, float h, float wx, float wy,
                    String to, float toX, float toY) {
        Hot t = hot(a, id, scene, name, x, y, w, h, wx, wy);
        t.exit = true;
        t.onLeft = q -> q.goTo(to, toX, toY);
        t.right = q -> "Look at " + name;
        t.onRight = q -> q.barnaby("That way is " + a.scenes.get(to).title + ".");
        return t;
    }

    /** Star map destinations (drawn by the screen; this is the logic). */
    public static final String[][] PLANETS = {
        {"perihelion", "Port Perihelion", "Frozen port. Scurvy. Vending machines with attitude."},
        {"kuiper", "Kuiper Belt Casino", "LOCKED: needs a crew without scurvy and a reason to gamble."},
        {"blazar", "Blazar Shipyards", "LOCKED: Coming in a later chapter."},
        {"core", "The Malady's Source", "LOCKED: You don't know where it is. Neither do we."},
    };

    public static void travel(Adventure a, int planet) {
        if (planet == 0) { a.goTo("dock", 1600, 250); return; }
        if (planet == 1 && a.ended) { a.say(MOTHER, "The Kuiper Belt Casino is Chapter Two, Captain. Chapter Two doesn't exist yet. Tell the developer."); return; }
        a.say(MOTHER, PLANETS[planet][2]);
    }

    public static void leaveMap(Adventure a) { a.goTo("ship", 400, 240); }
}
