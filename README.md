# The Malady of the Oort Cloud

A point-and-click comedy adventure in the style of The Curse of Monkey Island, set in space. You play Captain Barnaby Spacklethorpe, a pirate who got his license from a vending machine. This version is Chapter One: Port Perihelion, a frozen port at the edge of the Oort Cloud. Your crew has space scurvy, your navigator Gordon (a head in a jar) has frozen solid, the only cure in port is inside a vending machine that only accepts rhyming insults, and someone has frozen the harbormaster mid-sneeze.

Desktop only (Windows, Mac, Linux). Built with libGDX 1.14.2. All art is placeholder shapes drawn in code, and all sound and music is synthesized, so the game runs with no asset licensing questions. Real art and audio can replace it later without changing the game logic (see "Swapping in real art").

## How a game works

- Click the floor to walk. Left-click something to use it, right-click to look at it. Hovering shows both actions, written as jokes.
- Click an inventory item to pick it up, then click something in the world to use it there, or click another item to combine them. Right-click an item to look at it.
- Talk to people by clicking them. Pick dialogue lines with the mouse or the 1-9 keys.
- The to-do list (top-left) always shows your current goal. The pause menu shows all of them.
- **Hints:** press H, or click the ship's AI, M.O.T.H.E.R. Each press gives a more direct hint for your current to-do (3 levels).
- **Gordon:** once thawed, press G and he comments on wherever you are. On the dock he spots the clue you need.
- **Deaths:** some clicks kill Barnaby (licking the frozen harbormaster, opening the airlock, drinking the Liquid Nitrogen Grog). You get a joke and a sad trombone, then the game rewinds to just before that click. Nothing is ever lost. This can be turned off in Settings, and Barnaby refuses instead.
- **The star map** on the ship is the hub for the open world. Chapter One unlocks Port Perihelion; the other planets are shown and locked.

## Chapter One puzzles

| To-do | How it's solved |
|---|---|
| Dock without hitting the dock | Done at the start. You hit it twice. |
| Find something hot enough to thaw Gordon | Search the ship's couch for a doubloon. Give it to Zib at the Comet Bazaar for a heat lamp. |
| Thaw out Gordon | Use the heat lamp on Gordon's jar. |
| Learn vending machine comebacks | Find Old Salt's lucky spork in Zib's junk pile, give it to him in the cantina, then duel him. Every time you miss, he tells you the right comeback. |
| Get the scurvy cure out of the machine | Beat the Vend-O-Matic 3000 in an insult duel. |
| Cure the crew | Use the Scurvy-B-Gone Gummies on the crew on your ship. |
| Find out who froze the harbormaster | Press G on the dock so Gordon spots the curse pattern, ask Dolores the bartender about it, then use the heat lamp on the harbormaster. |

Finishing the last two to-dos ends the chapter.

### Difficulty

| | Casual | Mega-Malady |
|---|---|---|
| Heat lamp | Comes with a bulb | No bulb. Steal the "I" from the cantina's EXIT sign and combine it with the lamp. |
| Vending machine | Win 2 rounds | Win 3 rounds |
| Losses allowed vs. vending machine | 2 | 2 |
| Comebacks needed for the to-do | 2 | 3 |

### Insult duels

The opponent insults you, and you pick a comeback. The right comeback rhymes with the insult. You start knowing none. Old Salt teaches you one every time you get his insult wrong, and he picks insults you don't know yet. There are six insult/comeback pairs in `Content.INSULTS`.

## Controls

| Action | Mouse / keyboard |
|---|---|
| Walk, use | Left click |
| Look at | Right click |
| Put an item back | Right click empty space, or Esc |
| Hint from M.O.T.H.E.R. | H (or click the Hint chip) |
| Ask Gordon | G (or click the Gordon chip) |
| Show everything clickable | Hold Tab |
| Skip a line | Space or click |
| Pick a dialogue line | 1-9, or Up/Down + Enter, or click |
| Pause | Esc |
| Menus | Mouse, or arrow keys/WASD + Enter, Esc to go back, Q/E to switch settings tabs |
| Fullscreen | F11 |

Gamepad isn't supported in this version.

## UI

- Palette **#35 Amethyst Gold**: deep purple with treasure-gold accents.
- Layout **B** (list on the left over the live game scene). References: Hades, Slay the Spire.
- Fonts: Bangers (titles) and Poppins (everything else), both SIL Open Font License, in `assets/fonts/`.
- The one signature detail: a small icy comet whose tail points at the focused menu item.
- In-game screen follows Return to Monkey Island: hover text shows both mouse actions.
- Approved mockups are in `mockups/` (`main.png`, `hud.png`, `pause.png`, `settings.png`, `modal.png`). The built game follows them; the stand-in art in the mockups isn't final art.

## Running it

- **Windows:** double-click `Play Malady.bat`. The first run builds the game (needs Java 17 or newer, internet for the first build).
- **Terminal:** `./gradlew lwjgl3:run`
- **Runnable jar:** `./gradlew lwjgl3:dist`, then `java -jar lwjgl3/build/libs/Malady.jar`

Debug flags (work with any of the above):

| Flag | Does |
|---|---|
| `--solo` | Straight into a new game |
| `--mega` | Use Mega-Malady for `--solo` / `--autoplay` |
| `--autoplay` | A bot plays the walkthrough at normal speed |
| `--screen NAME` | Start on `title`, `settings`, `credits`, `quit`, `newgame`, `pause`, `dock`, `hud`, `market`, `cantina`, `starmap` or `end` |
| `--shot FILE SECONDS` | Save a screenshot after SECONDS, then quit |
| `--size WxH` | Window size (default 1600x900) |
| `--mouse X,Y` | Pin the mouse position (1920x1080 units) for screenshots |

## Project layout

```
core/      all game code
lwjgl3/    Launcher.java + the runnable jar build
assets/    sfx/, music/, fonts/
tools/     make_sfx.py (synthesizes every sound and both music loops)
mockups/   approved UI mockups (.html + .png)
Play Malady.bat
```

| File | What it does |
|---|---|
| `Adventure.java` | Headless rules: walking, hotspots, inventory, flags, to-dos, speech queue, dialogue choices, insult duels, deaths and rewind, save/load. No libGDX imports. |
| `Content.java` | Chapter One: every scene, hotspot, item, line of dialogue, insult, hint and puzzle. Add new chapters here. |
| `Bot.java` | Plays the game through the same calls as the mouse. Walkthrough mode (used by `--autoplay` and Sim) or random-clicking mode. |
| `Sim.java` | Headless check that the chapter can be finished on both difficulties, plus random-player stats and a save/load round trip. |
| `Malady.java` | The screen: title, play, pause, settings, credits, modals, HUD, inventory, speech, dialogue and duel menus, star map. |
| `Art.java` | Placeholder art: every scene, prop and character drawn with shapes. |
| `Ui.java` | Immediate-mode menu widgets (buttons, tabs, sliders, toggles, steppers), focus, fonts, panels, key prompts. |
| `Theme.java` | Palette, speaker colours and voices, type scale. |
| `Sfx.java` | Sound effects with throttling and two crossfading music loops (menu and game). |
| `Save.java` | Settings and the single save slot (libGDX Preferences). |

## How events reach the screen

The rules never play sound or draw. When something happens, `Adventure` adds an `Event(type, a, x, y, z)` to its list. `Malady.handleEvents()` turns each one into feedback: pickup chime and a toast, to-do chime and a toast plus an autosave, sad trombone and a red flash on death, a tape-rewind sound and scanlines on rewind, a rimshot and a screen shake for a landed comeback, a crowd "ooh" for a miss, and so on. Talking plays little voice blips pitched per character (`Theme.VOICE`).

## Swapping in real art

Each scene is 1920x1080 and its hotspots are rectangles in `Content.java`. To use painted art, draw a background texture per scene in `Art.scene()` instead of the shapes, and keep the hotspot rectangles lined up with the painting. Characters can move to cutout animation (Spine or DragonBones) without touching the rules: `Art.barnaby()` and the NPC methods are the only places that draw them.

Sounds: drop a WAV with the same name into `assets/sfx/` or `assets/music/` and it's used instead.

## Tuning constants (Adventure.java)

| Constant | Value | Meaning |
|---|---|---|
| `WALK_SPEED` | 430 | Pixels per second at the front of the floor (slower further back) |
| `LINE_BASE` | 1.1 s | Minimum time a line stays up |
| `LINE_PER_CHAR` | 0.05 s | Extra time per character, at 100% text speed |
| `MAX_INV` | 8 | Inventory slots |

## Last balance run

`./gradlew core:sim -Pruns=200`

```
walkthrough CASUAL finished 200/200  deaths 0  avg bot actions 23.0
walkthrough MEGA   finished 200/200  deaths 0  avg bot actions 25.0
random  skill 0.2 CASUAL finished 50/50  median clicks 832   avg deaths 45.4
random  skill 0.2 MEGA   finished 50/50  median clicks 1321  avg deaths 65.0
random  skill 0.8 CASUAL finished 50/50  median clicks 687   avg deaths 41.8
random  skill 0.8 MEGA   finished 50/50  median clicks 870   avg deaths 48.8
save/load round trip: ok
```

The chapter can't be soft-locked: even a bot clicking at random always finishes. The random bots die a lot because they keep clicking the deadly options, which is the joke.

## Not in this version

- Real painted art and character animation (everything is placeholder shapes).
- Voice acting (characters "talk" with pitched blips).
- Chapters past Port Perihelion; the star map shows them locked.
- Ink dialogue files. Dialogue is written in `Content.java` for now; moving it to Ink (via blade-ink) makes sense once there's a lot more of it.
- Ship-to-ship combat.
- Gamepad support and key rebinding.
- More than one save slot.
